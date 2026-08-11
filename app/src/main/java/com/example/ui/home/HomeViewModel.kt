package com.example.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import com.example.data.LocationRepository
import com.example.data.PrayerRepository
import com.example.data.SettingsDataStore
import com.example.data.database.AppDatabase
import com.example.data.database.PrayerRecord
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerDay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus

data class DaySummary(
  val dateString: String,
  val dayOfWeek: String,
  val dateLabel: String,
  val onTimeCount: Int,
  val lateCount: Int,
  val missedCount: Int,
  val pendingCount: Int,
  val progressPercentage: Int,
  val prayerRecords: Map<String, PrayerRecord>
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(context: Context) : ViewModel() {

  private val settings = SettingsDataStore(context)
  private val locationRepo = LocationRepository(context)
  private val prayerRepo = PrayerRepository()
  private val calculator = PrayerCalculator()

  private val database = AppDatabase.getInstance(context)
  private val dao = database.prayerRecordDao()

  private val _currentDate = MutableStateFlow(Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString())
  val currentDate: StateFlow<String> = _currentDate.asStateFlow()

  val todayRecords: StateFlow<Map<String, PrayerRecord>> = _currentDate.flatMapLatest { date ->
    dao.getRecordsForDate(date).map { list ->
      list.associateBy { it.prayerName }
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

  val totalHasanat: StateFlow<Int> = dao.getAllRecordsFlow().map { records ->
    var sum = records.sumOf { it.hasanatEarned }
    val recordsByDate = records.groupBy { it.date }
    for ((_, dateRecords) in recordsByDate) {
      val corePrayers = listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")
      val completedCore = dateRecords.filter { it.prayerName in corePrayers && (it.status == "DONE_ON_TIME" || it.status == "DONE_LATE") }
      if (completedCore.size == 5) {
        sum += 50
        val allOnTime = completedCore.all { it.status == "DONE_ON_TIME" }
        if (allOnTime) {
          sum += 100
        }
      }
    }
    sum
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  val last7DaysSummary: StateFlow<List<DaySummary>> = dao.getAllRecordsFlow().map { allRecordsList ->
    val currentLocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val corePrayers = listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")
    
    val recordsByDate = allRecordsList.groupBy { it.date }
    
    (0..6).map { i ->
      val date = currentLocalDate.minus(i, DateTimeUnit.DAY)
      val dateStr = date.toString()
      
      val dayRecords = recordsByDate[dateStr]?.associateBy { it.prayerName } ?: emptyMap()
      
      val onTimeCount = dayRecords.values.count { it.prayerName in corePrayers && it.status == "DONE_ON_TIME" }
      val lateCount = dayRecords.values.count { it.prayerName in corePrayers && it.status == "DONE_LATE" }
      val missedCount = dayRecords.values.count { it.prayerName in corePrayers && it.status == "MISSED" }
      val pendingCount = 5 - (onTimeCount + lateCount + missedCount)
      
      val progress = dayRecords.values
        .filter { it.prayerName in corePrayers }
        .sumOf { record ->
          when (record.status) {
            "DONE_ON_TIME" -> 20.0
            "DONE_LATE" -> (10.0 / 27.0) * 20.0
            else -> 0.0
          }
        }.let { kotlin.math.round(it).toInt() }
      
      val dayOfWeek = when (date.dayOfWeek.name) {
        "MONDAY" -> "Mon"
        "TUESDAY" -> "Tue"
        "WEDNESDAY" -> "Wed"
        "THURSDAY" -> "Thu"
        "FRIDAY" -> "Fri"
        "SATURDAY" -> "Sat"
        "SUNDAY" -> "Sun"
        else -> date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
      }
      
      val monthStr = when (date.month.name) {
        "JANUARY" -> "Jan"
        "FEBRUARY" -> "Feb"
        "MARCH" -> "Mar"
        "APRIL" -> "Apr"
        "MAY" -> "May"
        "JUNE" -> "Jun"
        "JULY" -> "Jul"
        "AUGUST" -> "Aug"
        "SEPTEMBER" -> "Sep"
        "OCTOBER" -> "Oct"
        "NOVEMBER" -> "Nov"
        "DECEMBER" -> "Dec"
        else -> date.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
      }
      
      val dateLabel = "$monthStr ${date.dayOfMonth}"
      
      DaySummary(
        dateString = dateStr,
        dayOfWeek = dayOfWeek,
        dateLabel = dateLabel,
        onTimeCount = onTimeCount,
        lateCount = lateCount,
        missedCount = missedCount,
        pendingCount = pendingCount,
        progressPercentage = progress,
        prayerRecords = dayRecords
      )
    }.reversed()
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
  val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

  private var tickerJob: Job? = null
  private var lastGpsFetchTime: Long = 0L
  private var lastGpsLocation: Pair<Double, Double>? = null

  init {
    startStateCollection()
  }

  private fun startStateCollection() {
    viewModelScope.launch {
      combine<Any, RecalculateParams>(
        settings.locationSourceFlow,
        settings.cityNameFlow,
        settings.latitudeFlow,
        settings.longitudeFlow,
        settings.calculationMethodFlow,
        settings.madhabFlow,
        settings.is24HourFlow
      ) { array ->
        val source = array[0] as String
        val city = array[1] as String
        val manualLat = array[2] as Double
        val manualLon = array[3] as Double
        val method = array[4] as CalculationMethod
        val madhab = array[5] as Madhab
        val is24Hour = array[6] as Boolean
        RecalculateParams(source, city, manualLat, manualLon, method, madhab, is24Hour)
      }.collect { params ->
        startTicker(params)
      }
    }
  }

  private fun startTicker(params: RecalculateParams) {
    tickerJob?.cancel()
    tickerJob = viewModelScope.launch {
      while (true) {
        try {
          val now = Clock.System.now()
          val timeZone = TimeZone.currentSystemDefault()
          val todayLocalDate = now.toLocalDateTime(timeZone).date
          _currentDate.value = todayLocalDate.toString()

          // Determine coordinates
          val lat: Double
          val lon: Double
          val displayCityName: String

          if (params.source == "auto") {
            if (locationRepo.hasLocationPermission()) {
              val currentTime = System.currentTimeMillis()
              val gpsLoc = if (lastGpsLocation == null || currentTime - lastGpsFetchTime > 300000L) {
                val fetched = locationRepo.getCurrentLocation()
                if (fetched != null) {
                  lastGpsLocation = fetched
                  lastGpsFetchTime = currentTime
                }
                fetched ?: lastGpsLocation
              } else {
                lastGpsLocation
              }

              if (gpsLoc != null) {
                lat = gpsLoc.first
                lon = gpsLoc.second
                displayCityName = "Current Location"
              } else {
                lat = params.manualLat
                lon = params.manualLon
                displayCityName = params.city
              }
            } else {
              _uiState.value = HomeUiState.PermissionRequired
              delay(1000)
              continue
            }
          } else {
            lat = params.manualLat
            lon = params.manualLon
            displayCityName = params.city
          }

          // Compute yesterday, today, and tomorrow times
          val yesterdayLocalDate = LocalDate.fromEpochDays(todayLocalDate.toEpochDays() - 1)
          val tomorrowLocalDate = LocalDate.fromEpochDays(todayLocalDate.toEpochDays() + 1)

          val yesterdayTimes = prayerRepo.getPrayerTimes(lat, lon, yesterdayLocalDate, params.method, params.madhab)
          val todayTimes = prayerRepo.getPrayerTimes(lat, lon, todayLocalDate, params.method, params.madhab)
          val tomorrowTimes = prayerRepo.getPrayerTimes(lat, lon, tomorrowLocalDate, params.method, params.madhab)

          val prayerDay = calculator.calculatePrayerDay(
            yesterdayTimes = yesterdayTimes,
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            now = now,
            timeZone = timeZone,
            locationName = displayCityName,
            is24Hour = params.is24Hour
          )

          _uiState.value = HomeUiState.Success(prayerDay)

        } catch (e: Exception) {
          _uiState.value = HomeUiState.CalculationError(e.message ?: "Unknown calculation error")
        }
        delay(1000)
      }
    }
  }

  fun updateManualLocation(city: String, lat: Double, lon: Double) {
    viewModelScope.launch {
      settings.setManualLocation(city, lat, lon)
    }
  }

  fun setLocationSource(source: String) {
    viewModelScope.launch {
      settings.setLocationSource(source)
    }
  }

  fun logPrayer(date: String, prayerName: String, status: String) {
    viewModelScope.launch {
      val id = "${date}_${prayerName}"
      if (status == "PENDING") {
        dao.deleteRecordById(id)
      } else {
        val score = when (status) {
          "DONE_ON_TIME" -> 27
          "DONE_LATE" -> 10
          else -> 0
        }
        val record = PrayerRecord(
          id = id,
          date = date,
          prayerName = prayerName,
          status = status,
          loggedAtMs = System.currentTimeMillis(),
          hasanatEarned = score
        )
        dao.insertOrUpdateRecord(record)
      }
    }
  }

  private data class RecalculateParams(
    val source: String,
    val city: String,
    val manualLat: Double,
    val manualLon: Double,
    val method: CalculationMethod,
    val madhab: Madhab,
    val is24Hour: Boolean
  )
}
