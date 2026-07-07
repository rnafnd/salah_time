package com.example.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.database.PrayerRecord
import com.example.domain.PrayerDay
import com.example.domain.PrayerPeriod
import com.example.location.CityPickerDialog
import com.example.ui.theme.DesignTokens

enum class HomeUiKind { Loading, Success, PermissionRequired, LocationUnavailable, CalculationError }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  viewModel: HomeViewModel,
  onNavigateToSettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsState()
  val totalHasanat by viewModel.totalHasanat.collectAsState()
  val todayRecords by viewModel.todayRecords.collectAsState()
  val currentDate by viewModel.currentDate.collectAsState()

  var showCityPicker by remember { mutableStateOf(false) }

  // Permission Launcher
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { permissions ->
    val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
    val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
    if (fineGranted || coarseGranted) {
      viewModel.setLocationSource("auto")
    } else {
      viewModel.setLocationSource("manual")
    }
  }

  Scaffold(
    containerColor = DesignTokens.Colors.Background,
    modifier = modifier.testTag("home_screen")
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      val uiStateKind = when (uiState) {
        is HomeUiState.Loading -> HomeUiKind.Loading
        is HomeUiState.Success -> HomeUiKind.Success
        is HomeUiState.PermissionRequired -> HomeUiKind.PermissionRequired
        is HomeUiState.LocationUnavailable -> HomeUiKind.LocationUnavailable
        is HomeUiState.CalculationError -> HomeUiKind.CalculationError
      }

      AnimatedContent(
        targetState = uiStateKind,
        transitionSpec = {
          fadeIn(animationSpec = tween(DesignTokens.Animation.TransitionDurationMillis)) togetherWith
            fadeOut(animationSpec = tween(DesignTokens.Animation.TransitionDurationMillis))
        },
        label = "HomeUiState"
      ) { kind ->
        when (kind) {
          HomeUiKind.Loading -> {
            LoadingStateView()
          }

          HomeUiKind.Success -> {
            val successState = uiState as? HomeUiState.Success
            if (successState != null) {
              HomeScreenContent(
                prayerDay = successState.prayerDay,
                totalHasanat = totalHasanat,
                todayRecords = todayRecords,
                currentDate = currentDate,
                onLogPrayer = viewModel::logPrayer,
                onNavigateToSettings = onNavigateToSettings,
                onLocationClick = { showCityPicker = true }
              )
            }
          }

          HomeUiKind.PermissionRequired -> {
            PermissionRequiredView(
              onRequestPermission = {
                permissionLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                  )
                )
              },
              onSelectCityManually = { showCityPicker = true }
            )
          }

          HomeUiKind.LocationUnavailable -> {
            LocationUnavailableView(
              onRetry = { viewModel.setLocationSource("auto") },
              onSelectCityManually = { showCityPicker = true }
            )
          }

          HomeUiKind.CalculationError -> {
            val errorState = uiState as? HomeUiState.CalculationError
            ErrorStateView(
              message = errorState?.message ?: "Unknown error",
              onRetry = { viewModel.setLocationSource("manual") }
            )
          }
        }
      }

      if (showCityPicker) {
        CityPickerDialog(
          onDismissRequest = { showCityPicker = false },
          onCitySelected = { city ->
            viewModel.updateManualLocation(city.displayName, city.latitude, city.longitude)
            viewModel.setLocationSource("manual")
          }
        )
      }
    }
  }
}

@Composable
fun HomeScreenContent(
  prayerDay: PrayerDay,
  totalHasanat: Int,
  todayRecords: Map<String, PrayerRecord>,
  currentDate: String,
  onLogPrayer: (String, String, String) -> Unit,
  onNavigateToSettings: () -> Unit,
  onLocationClick: () -> Unit
) {
  var selectedPrayerToLog by remember { mutableStateOf<com.example.domain.PrayerTimeItem?>(null) }

  val corePrayers = listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")
  val completedCount = todayRecords.values.count { it.prayerName in corePrayers && (it.status == "DONE_ON_TIME" || it.status == "DONE_LATE") }
  val missedCount = todayRecords.values.count { it.prayerName in corePrayers && it.status == "MISSED" }
  val onTimeCount = todayRecords.values.count { it.prayerName in corePrayers && it.status == "DONE_ON_TIME" }
  val progressPercentage = todayRecords.values
    .filter { it.prayerName in corePrayers }
    .sumOf { record ->
      when (record.status) {
        "DONE_ON_TIME" -> 20.0
        "DONE_LATE" -> (10.0 / 27.0) * 20.0
        else -> 0.0
      }
    }.let { kotlin.math.round(it).toInt() }

  val earnedToday = remember(todayRecords) {
    var base = todayRecords.values.sumOf { it.hasanatEarned }
    val completedCore = todayRecords.values.filter { it.prayerName in corePrayers && (it.status == "DONE_ON_TIME" || it.status == "DONE_LATE") }
    if (completedCore.size == 5) {
      base += 50
      if (completedCore.all { it.status == "DONE_ON_TIME" }) {
        base += 100
      }
    }
    base
  }

  val currentPeriodLocalized = when (prayerDay.currentPrayer) {
    PrayerPeriod.FAJR -> stringResource(R.string.fajr)
    PrayerPeriod.SUNRISE -> stringResource(R.string.sunrise)
    PrayerPeriod.DHUHR -> stringResource(R.string.dhuhr)
    PrayerPeriod.ASR -> stringResource(R.string.asr)
    PrayerPeriod.MAGHRIB -> stringResource(R.string.maghrib)
    PrayerPeriod.ISHA -> stringResource(R.string.isha)
    PrayerPeriod.NIGHT -> stringResource(R.string.night_period)
  }

  val nextPrayerLocalized = when (prayerDay.nextPrayer) {
    PrayerPeriod.FAJR -> stringResource(R.string.fajr)
    PrayerPeriod.SUNRISE -> stringResource(R.string.sunrise)
    PrayerPeriod.DHUHR -> stringResource(R.string.dhuhr)
    PrayerPeriod.ASR -> stringResource(R.string.asr)
    PrayerPeriod.MAGHRIB -> stringResource(R.string.maghrib)
    PrayerPeriod.ISHA -> stringResource(R.string.isha)
    PrayerPeriod.NIGHT -> stringResource(R.string.night_period)
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .drawBehind {
        // A breathtakingly subtle golden radial gradient in the top-center to simulate sun/spiritual dawn
        val glowRadius = size.width * 1.3f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color(0xFFF5C35B).copy(alpha = 0.05f),
              Color(0xFFF5C35B).copy(alpha = 0.01f),
              Color.Transparent
            ),
            center = Offset(size.width / 2f, size.height * 0.25f),
            radius = glowRadius
          ),
          radius = glowRadius,
          center = Offset(size.width / 2f, size.height * 0.25f)
        )
      }
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = DesignTokens.Spacing.Medium)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

      // Header Area: Location Selector & Settings Button
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = DesignTokens.Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(DesignTokens.Radius.Small))
            .clickable(onClick = onLocationClick)
            .testTag("location_header")
            .padding(4.dp)
        ) {
          Text(
            text = stringResource(R.string.current_location).uppercase(),
            style = DesignTokens.Typography.Caption.copy(
              color = Color(0xFF6B6A70),
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.5.sp
            )
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Place,
              contentDescription = "Change Location",
              tint = DesignTokens.Colors.PrimaryGold,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = prayerDay.locationName,
              style = DesignTokens.Typography.SectionTitle.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
              ),
              color = DesignTokens.Colors.PrimaryText
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
              imageVector = Icons.Outlined.KeyboardArrowDown,
              contentDescription = null,
              tint = DesignTokens.Colors.SecondaryText,
              modifier = Modifier.size(16.dp)
            )
          }
        }

        // Circular Premium Settings Button
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xFF16151A))
            .clickable(onClick = onNavigateToSettings)
            .testTag("settings_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = "Open Settings",
            tint = DesignTokens.Colors.PrimaryText,
            modifier = Modifier.size(22.dp)
          )
        }
      }

      // Gregorian & Hijri Date Label
      Text(
        text = prayerDay.dateLabel.uppercase(),
        style = DesignTokens.Typography.Caption.copy(
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.2.sp,
          color = Color(0xFF8E8D94)
        ),
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 16.dp),
        textAlign = TextAlign.Start
      )

      // Sun Arc View Canvas
      SunArcView(
        sunAngle = prayerDay.sunAngle,
        todayTimes = prayerDay.todayTimes,
        nextPrayerName = nextPrayerLocalized,
        countdown = prayerDay.countdown,
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = DesignTokens.Spacing.Small)
      )

      Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

      // Today's Complete Timetable list
      Text(
        text = stringResource(R.string.todays_timetable).uppercase(),
        style = DesignTokens.Typography.Caption.copy(
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.2.sp,
          color = DesignTokens.Colors.SecondaryGold
        ),
        modifier = Modifier
          .align(Alignment.Start)
          .padding(start = 4.dp, bottom = DesignTokens.Spacing.Small, top = DesignTokens.Spacing.Small)
      )

      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
        border = DesignTokens.CardStroke
      ) {
        Column(modifier = Modifier.padding(8.dp)) {
          prayerDay.todayTimes.forEach { item ->
            val isCurrent = item.isActive
            val canLog = item.period in listOf(PrayerPeriod.FAJR, PrayerPeriod.DHUHR, PrayerPeriod.ASR, PrayerPeriod.MAGHRIB, PrayerPeriod.ISHA)
            val localizedName = when (item.period) {
              PrayerPeriod.FAJR -> stringResource(R.string.fajr)
              PrayerPeriod.SUNRISE -> stringResource(R.string.sunrise)
              PrayerPeriod.DHUHR -> stringResource(R.string.dhuhr)
              PrayerPeriod.ASR -> stringResource(R.string.asr)
              PrayerPeriod.MAGHRIB -> stringResource(R.string.maghrib)
              PrayerPeriod.ISHA -> stringResource(R.string.isha)
              PrayerPeriod.NIGHT -> stringResource(R.string.night_period)
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("prayer_row_${item.period.name.lowercase()}")
                .clip(RoundedCornerShape(16.dp))
                .background(if (isCurrent) DesignTokens.Colors.PrimaryGold.copy(alpha = 0.08f) else Color.Transparent)
                .clickable(enabled = canLog) { selectedPrayerToLog = item }
                .border(
                  width = if (isCurrent) 1.5.dp else 0.dp,
                  color = if (isCurrent) DesignTokens.Colors.PrimaryGold.copy(alpha = 0.25f) else Color.Transparent,
                  shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = when (item.period) {
                    PrayerPeriod.FAJR -> Icons.Outlined.Bedtime
                    PrayerPeriod.SUNRISE -> Icons.Outlined.WbTwilight
                    PrayerPeriod.DHUHR -> Icons.Outlined.WbSunny
                    PrayerPeriod.ASR -> Icons.Outlined.FilterDrama
                    PrayerPeriod.MAGHRIB -> Icons.Outlined.WbTwilight
                    PrayerPeriod.ISHA -> Icons.Outlined.NightsStay
                    else -> Icons.Outlined.WbSunny
                  },
                  contentDescription = null,
                  tint = if (isCurrent) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                  text = localizedName,
                  style = DesignTokens.Typography.Body.copy(
                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Bold,
                    fontSize = 15.sp
                  ),
                  color = if (isCurrent) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.PrimaryText
                )
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = item.formattedTime,
                  style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                    fontSize = 14.sp,
                    color = if (isCurrent) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.PrimaryText
                  )
                )

                if (canLog) {
                  Spacer(modifier = Modifier.width(12.dp))
                  val record = todayRecords[item.period.name]
                  if (record != null) {
                    val (badgeText, badgeColor) = when (record.status) {
                      "DONE_ON_TIME" -> stringResource(R.string.on_time) to Color(0xFF81C784)
                      "DONE_LATE" -> stringResource(R.string.late) to Color(0xFFFFB74D)
                      "MISSED" -> stringResource(R.string.missed) to Color(0xFFE57373)
                      else -> stringResource(R.string.pending) to Color(0xFF8E8D94)
                    }
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                        .border(1.dp, badgeColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                      Text(
                        text = badgeText,
                        style = DesignTokens.Typography.Caption.copy(
                          fontWeight = FontWeight.Bold,
                          fontSize = 10.sp
                        ),
                        color = badgeColor
                      )
                    }
                  } else {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(DesignTokens.Colors.PrimaryGold.copy(alpha = 0.05f))
                        .border(1.dp, DesignTokens.Colors.PrimaryGold.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Outlined.Add,
                          contentDescription = null,
                          tint = DesignTokens.Colors.PrimaryGold,
                          modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                          text = stringResource(R.string.pending),
                          style = DesignTokens.Typography.Caption.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                          ),
                          color = DesignTokens.Colors.SecondaryText
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Premium Bold Typography Hero Segment
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(180.dp),
        contentAlignment = Alignment.Center
      ) {
        // Massive Background Number
        Text(
          text = String.format("%02d", progressPercentage),
          style = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 175.sp,
            letterSpacing = (-10).sp,
            color = DesignTokens.Colors.PrimaryGold.copy(alpha = 0.04f)
          ),
          textAlign = TextAlign.Center,
          maxLines = 1
        )

        // Foreground Content
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "${progressPercentage}%",
            style = TextStyle(
              fontFamily = FontFamily.SansSerif,
              fontWeight = FontWeight.Black,
              fontSize = 105.sp,
              letterSpacing = (-4).sp,
              color = DesignTokens.Colors.PrimaryGold
            ),
            modifier = Modifier.testTag("progress_percentage"),
            textAlign = TextAlign.Center
          )
          Text(
            text = stringResource(R.string.of_spiritual_journey),
            style = TextStyle(
              fontFamily = FontFamily.SansSerif,
              fontWeight = FontWeight.Bold,
              fontSize = 20.sp,
              color = DesignTokens.Colors.PrimaryText
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(y = (-12).dp)
          )
          Text(
            text = stringResource(R.string.on_time_progress, onTimeCount),
            style = TextStyle(
              fontFamily = FontFamily.Serif,
              fontStyle = FontStyle.Italic,
              fontSize = 15.sp,
              color = DesignTokens.Colors.SecondaryText
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier
              .offset(y = (-8).dp)
              .testTag("progress_label")
          )
        }
      }

      // Micro-thin sleek horizontal progress track
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp)
          .clip(RoundedCornerShape(DesignTokens.Radius.Full))
          .background(DesignTokens.Colors.Divider)
      ) {
        val progressFraction = progressPercentage / 100f

        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(progressFraction)
            .background(
              Brush.horizontalGradient(
                colors = listOf(
                  DesignTokens.Colors.SecondaryGold,
                  DesignTokens.Colors.PrimaryGold
                )
              )
            )
        )
      }

      // High-Fidelity 2-Column Symmetric Grid Cards (Row 2 - Hasanat & Logs)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 16.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Card 3: Hasanat Score
        Card(
          modifier = Modifier
            .weight(1f)
            .height(135.dp),
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
          border = DesignTokens.CardStroke
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
          ) {
            Icon(
              imageVector = Icons.Outlined.Star,
              contentDescription = null,
              tint = DesignTokens.Colors.PrimaryGold,
              modifier = Modifier.size(20.dp)
            )
            Column {
              Text(
                text = stringResource(R.string.hasanat_score),
                style = DesignTokens.Typography.Caption.copy(
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF6B6A70)
                )
              )
              Text(
                text = "${totalHasanat}★",
                style = DesignTokens.Typography.SectionTitle.copy(
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold
                ),
                color = DesignTokens.Colors.PrimaryText
              )
              Text(
                text = stringResource(R.string.earned_today, earnedToday),
                style = DesignTokens.Typography.Caption.copy(
                  fontSize = 11.sp,
                  color = DesignTokens.Colors.PrimaryGold
                )
              )
            }
          }
        }

        // Card 4: Today's Logs Tracker
        Card(
          modifier = Modifier
            .weight(1f)
            .height(135.dp),
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
          border = DesignTokens.CardStroke
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
          ) {
            Icon(
              imageVector = Icons.Outlined.TrackChanges,
              contentDescription = null,
              tint = DesignTokens.Colors.PrimaryGold,
              modifier = Modifier.size(20.dp)
            )
            Column {
              Text(
                text = stringResource(R.string.logged_status),
                style = DesignTokens.Typography.Caption.copy(
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF6B6A70)
                )
              )
              Text(
                text = stringResource(R.string.prayers_completed, completedCount),
                style = DesignTokens.Typography.SectionTitle.copy(
                  fontSize = 14.sp,
                  fontWeight = FontWeight.ExtraBold
                ),
                color = DesignTokens.Colors.PrimaryText
              )
              Text(
                text = if (missedCount > 0) "${missedCount} Missed" else "All On Track",
                style = DesignTokens.Typography.Caption.copy(
                  fontSize = 11.sp,
                  color = if (missedCount > 0) Color(0xFFE57373) else DesignTokens.Colors.SecondaryText
                )
              )
            }
          }
        }
      }
    }
  }

  // Tactile Floating Dialog to log prayers
  if (selectedPrayerToLog != null) {
    val prayerItem = selectedPrayerToLog!!
    val currentRecord = todayRecords[prayerItem.period.name]
    val currentStatus = currentRecord?.status ?: "PENDING"
    
    val prayerNameLocalized = when (prayerItem.period) {
      PrayerPeriod.FAJR -> stringResource(R.string.fajr)
      PrayerPeriod.DHUHR -> stringResource(R.string.dhuhr)
      PrayerPeriod.ASR -> stringResource(R.string.asr)
      PrayerPeriod.MAGHRIB -> stringResource(R.string.maghrib)
      PrayerPeriod.ISHA -> stringResource(R.string.isha)
      else -> prayerItem.period.displayName
    }

    AlertDialog(
      onDismissRequest = { selectedPrayerToLog = null },
      title = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
          Text(
            text = stringResource(R.string.log_prayer_title, prayerNameLocalized),
            style = DesignTokens.Typography.SectionTitle.copy(fontWeight = FontWeight.Bold),
            color = DesignTokens.Colors.PrimaryText,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.log_prayer_subtitle),
            style = DesignTokens.Typography.Caption,
            color = DesignTokens.Colors.SecondaryText,
            textAlign = TextAlign.Center
          )
        }
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Done On Time
          val isOnTimeSelected = currentStatus == "DONE_ON_TIME"
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onLogPrayer(currentDate, prayerItem.period.name, "DONE_ON_TIME")
                selectedPrayerToLog = null
              },
            colors = CardDefaults.cardColors(
              containerColor = if (isOnTimeSelected) DesignTokens.Colors.PrimaryGold.copy(alpha = 0.15f) else DesignTokens.Colors.CardBackground
            ),
            border = androidx.compose.foundation.BorderStroke(
              width = if (isOnTimeSelected) 2.dp else 1.dp,
              color = if (isOnTimeSelected) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.Divider
            ),
            shape = RoundedCornerShape(16.dp)
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = if (isOnTimeSelected) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText,
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = stringResource(R.string.mark_on_time),
                  style = DesignTokens.Typography.Body.copy(fontWeight = FontWeight.Bold),
                  color = if (isOnTimeSelected) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.PrimaryText
                )
              }
            }
          }

          // Done Late
          val isLateSelected = currentStatus == "DONE_LATE"
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onLogPrayer(currentDate, prayerItem.period.name, "DONE_LATE")
                selectedPrayerToLog = null
              },
            colors = CardDefaults.cardColors(
              containerColor = if (isLateSelected) DesignTokens.Colors.PrimaryGold.copy(alpha = 0.1f) else DesignTokens.Colors.CardBackground
            ),
            border = androidx.compose.foundation.BorderStroke(
              width = if (isLateSelected) 2.dp else 1.dp,
              color = if (isLateSelected) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.Divider
            ),
            shape = RoundedCornerShape(16.dp)
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                tint = if (isLateSelected) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText,
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = stringResource(R.string.mark_late),
                  style = DesignTokens.Typography.Body.copy(fontWeight = FontWeight.Bold),
                  color = if (isLateSelected) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.PrimaryText
                )
              }
            }
          }

          // Missed
          val isMissedSelected = currentStatus == "MISSED"
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onLogPrayer(currentDate, prayerItem.period.name, "MISSED")
                selectedPrayerToLog = null
              },
            colors = CardDefaults.cardColors(
              containerColor = if (isMissedSelected) Color(0xFF421C1C) else DesignTokens.Colors.CardBackground
            ),
            border = androidx.compose.foundation.BorderStroke(
              width = if (isMissedSelected) 2.dp else 1.dp,
              color = if (isMissedSelected) Color(0xFFE57373) else DesignTokens.Colors.Divider
            ),
            shape = RoundedCornerShape(16.dp)
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Outlined.Cancel,
                contentDescription = null,
                tint = if (isMissedSelected) Color(0xFFE57373) else DesignTokens.Colors.SecondaryText,
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = stringResource(R.string.mark_missed),
                  style = DesignTokens.Typography.Body.copy(fontWeight = FontWeight.Bold),
                  color = if (isMissedSelected) Color(0xFFE57373) else DesignTokens.Colors.PrimaryText
                )
              }
            }
          }

          if (currentStatus != "PENDING") {
            // Reset Option
            TextButton(
              onClick = {
                onLogPrayer(currentDate, prayerItem.period.name, "PENDING")
                selectedPrayerToLog = null
              },
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = stringResource(R.string.mark_pending),
                color = Color(0xFFE57373),
                fontWeight = FontWeight.Medium
              )
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(
          onClick = { selectedPrayerToLog = null }
        ) {
          Text("Close", color = DesignTokens.Colors.PrimaryGold)
        }
      },
      containerColor = DesignTokens.Colors.Background,
      shape = RoundedCornerShape(24.dp)
    )
  }
}

@Composable
fun LoadingStateView() {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      CircularProgressIndicator(color = DesignTokens.Colors.PrimaryGold)
      Spacer(modifier = Modifier.height(DesignTokens.Spacing.Medium))
      Text("Calculating Prayer Times...", style = DesignTokens.Typography.Body, color = DesignTokens.Colors.PrimaryText)
    }
  }
}

@Composable
fun PermissionRequiredView(
  onRequestPermission: () -> Unit,
  onSelectCityManually: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(DesignTokens.Spacing.Large),
    contentAlignment = Alignment.Center
  ) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(DesignTokens.Radius.Large),
      colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
      border = DesignTokens.CardStroke
    ) {
      Column(
        modifier = Modifier.padding(DesignTokens.Spacing.Large),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Icon(
          imageVector = Icons.Outlined.MyLocation,
          contentDescription = null,
          tint = DesignTokens.Colors.PrimaryGold,
          modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Medium))
        Text(
          "Location Permission Required",
          style = DesignTokens.Typography.SectionTitle.copy(fontWeight = FontWeight.Bold),
          textAlign = TextAlign.Center,
          color = DesignTokens.Colors.PrimaryText
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))
        Text(
          "Salah Time needs your location to compute extremely accurate local prayer times offline.",
          style = DesignTokens.Typography.Body,
          textAlign = TextAlign.Center,
          color = DesignTokens.Colors.SecondaryText
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Large))

        Button(
          onClick = onRequestPermission,
          colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.PrimaryGold),
          shape = RoundedCornerShape(DesignTokens.Radius.Medium),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("request_permission_button")
        ) {
          Text("Grant Permission", color = DesignTokens.Colors.Background, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

        OutlinedButton(
          onClick = onSelectCityManually,
          shape = RoundedCornerShape(DesignTokens.Radius.Medium),
          border = DesignTokens.CardStroke,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("select_city_manually_button")
        ) {
          Text("Choose City Manually", color = DesignTokens.Colors.PrimaryGold)
        }
      }
    }
  }
}

@Composable
fun LocationUnavailableView(
  onRetry: () -> Unit,
  onSelectCityManually: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(DesignTokens.Spacing.Large),
    contentAlignment = Alignment.Center
  ) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(DesignTokens.Radius.Large),
      colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
      border = DesignTokens.CardStroke
    ) {
      Column(
        modifier = Modifier.padding(DesignTokens.Spacing.Large),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Icon(
          imageVector = Icons.Outlined.LocationDisabled,
          contentDescription = null,
          tint = DesignTokens.Colors.Warning,
          modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Medium))
        Text(
          "Location Unavailable",
          style = DesignTokens.Typography.SectionTitle.copy(fontWeight = FontWeight.Bold),
          textAlign = TextAlign.Center,
          color = DesignTokens.Colors.PrimaryText
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))
        Text(
          "We couldn't get a GPS lock. You can retry or choose a predefined city manually.",
          style = DesignTokens.Typography.Body,
          textAlign = TextAlign.Center,
          color = DesignTokens.Colors.SecondaryText
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Large))

        Button(
          onClick = onRetry,
          colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.PrimaryGold),
          shape = RoundedCornerShape(DesignTokens.Radius.Medium),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Retry GPS", color = DesignTokens.Colors.Background, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

        OutlinedButton(
          onClick = onSelectCityManually,
          shape = RoundedCornerShape(DesignTokens.Radius.Medium),
          border = DesignTokens.CardStroke,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Choose City Manually", color = DesignTokens.Colors.PrimaryGold)
        }
      }
    }
  }
}

@Composable
fun ErrorStateView(message: String, onRetry: () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(DesignTokens.Spacing.Large),
    contentAlignment = Alignment.Center
  ) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(DesignTokens.Radius.Large),
      colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
      border = DesignTokens.CardStroke
    ) {
      Column(
        modifier = Modifier.padding(DesignTokens.Spacing.Large),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Icon(
          imageVector = Icons.Outlined.ErrorOutline,
          contentDescription = null,
          tint = DesignTokens.Colors.Warning,
          modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Medium))
        Text(
          "Calculation Error",
          style = DesignTokens.Typography.SectionTitle.copy(fontWeight = FontWeight.Bold),
          textAlign = TextAlign.Center,
          color = DesignTokens.Colors.PrimaryText
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))
        Text(
          message,
          style = DesignTokens.Typography.Body,
          textAlign = TextAlign.Center,
          color = DesignTokens.Colors.SecondaryText
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Large))

        Button(
          onClick = onRetry,
          colors = ButtonDefaults.buttonColors(containerColor = DesignTokens.Colors.PrimaryGold),
          shape = RoundedCornerShape(DesignTokens.Radius.Medium),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Reset to Predefined City", color = DesignTokens.Colors.Background)
        }
      }
    }
  }
}
