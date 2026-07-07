package com.example.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import com.example.MainActivity
import com.example.data.PrayerRepository
import com.example.data.SettingsDataStore
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerDay
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class PrayerWidget : GlanceAppWidget() {

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    // 1. Fetch current settings synchronously BEFORE calling provideContent (which is safe inside suspend fun)
    val settings = SettingsDataStore(context)
    val prayerRepo = PrayerRepository()
    val calculator = PrayerCalculator()

    var currentPrayerName = "---"
    var nextPrayerName = "---"
    var countdownText = "--:--:--"
    var progressText = ""
    var displayCity = "Salah Time"
    var bitmap: Bitmap? = null

    try {
      val lat = settings.latitudeFlow.first()
      val lon = settings.longitudeFlow.first()
      val city = settings.cityNameFlow.first()
      val method = settings.calculationMethodFlow.first()
      val madhab = settings.madhabFlow.first()
      val is24Hour = settings.is24HourFlow.first()

      displayCity = city.split(",").firstOrNull() ?: city

      val now = Clock.System.now()
      val timeZone = TimeZone.currentSystemDefault()
      val todayLocalDate = now.toLocalDateTime(timeZone).date

      val yesterdayLocalDate = LocalDate.fromEpochDays(todayLocalDate.toEpochDays() - 1)
      val tomorrowLocalDate = LocalDate.fromEpochDays(todayLocalDate.toEpochDays() + 1)

      val yesterdayTimes = prayerRepo.getPrayerTimes(lat, lon, yesterdayLocalDate, method, madhab)
      val todayTimes = prayerRepo.getPrayerTimes(lat, lon, todayLocalDate, method, madhab)
      val tomorrowTimes = prayerRepo.getPrayerTimes(lat, lon, tomorrowLocalDate, method, madhab)

      val prayerDay = calculator.calculatePrayerDay(
        yesterdayTimes = yesterdayTimes,
        todayTimes = todayTimes,
        tomorrowTimes = tomorrowTimes,
        now = now,
        timeZone = timeZone,
        locationName = city,
        is24Hour = is24Hour
      )

      currentPrayerName = prayerDay.currentPrayer.displayName
      nextPrayerName = prayerDay.nextPrayer.displayName
      countdownText = prayerDay.countdown
      progressText = "${(prayerDay.progress * 100).toInt()}% through"

      // Render Arc to Bitmap at 250dp x 110dp scale for Widget
      val density = context.resources.displayMetrics.density
      val wPx = (250 * density).toInt()
      val hPx = (110 * density).toInt()

      bitmap = ArcBitmapRenderer.renderArcToBitmap(
        sunAngle = prayerDay.sunAngle,
        todayTimes = prayerDay.todayTimes,
        width = wPx,
        height = hPx
      )

    } catch (e: Exception) {
      countdownText = "Offline"
    }

    // 2. Build Widget UI using the resolved local state values
    provideContent {
      Column(
        modifier = GlanceModifier
          .fillMaxSize()
          .background(ColorProvider(Color(0xFF0E0E0E))) // Luxury Dark Widget card
          .padding(12.dp)
          .clickable(actionStartActivity<MainActivity>()),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.Vertical.Top
      ) {
        // Header Row
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
          verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
          Text(
            text = "Salah Time",
            style = TextStyle(
              color = ColorProvider(Color(0xFFA5A5A5)),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          )
          Spacer(modifier = GlanceModifier.defaultWeight())
          Text(
            text = displayCity,
            style = TextStyle(
              color = ColorProvider(Color(0xFFA5A5A5)),
              fontSize = 11.sp
            )
          )
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        // Sun-arc rendered bitmap image
        Box(
          modifier = GlanceModifier
            .fillMaxWidth()
            .height(100.dp),
          contentAlignment = Alignment.Center
        ) {
          if (bitmap != null) {
            Image(
              provider = ImageProvider(bitmap),
              contentDescription = "Prayer path arc visualization",
              modifier = GlanceModifier.fillMaxSize()
            )
          } else {
            Box(
              modifier = GlanceModifier.fillMaxSize(),
              contentAlignment = Alignment.Center
            ) {
              Text(
                "---",
                style = TextStyle(color = ColorProvider(Color(0xFFA5A5A5)))
              )
            }
          }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        // Footer showing current prayer, countdown, and progress
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
          verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
          Column {
            Text(
              text = currentPrayerName,
              style = TextStyle(
                color = ColorProvider(Color(0xFFF5C35B)), // Gold active prayer
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
            )
            Text(
              text = progressText,
              style = TextStyle(
                color = ColorProvider(Color(0xFFA5A5A5)),
                fontSize = 10.sp
              )
            )
          }

          Spacer(modifier = GlanceModifier.defaultWeight())

          Column(horizontalAlignment = Alignment.Horizontal.End) {
            Text(
              text = countdownText,
              style = TextStyle(
                color = ColorProvider(Color(0xFFF7F7F7)),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
            )
            Text(
              text = "until $nextPrayerName",
              style = TextStyle(
                color = ColorProvider(Color(0xFFA5A5A5)),
                fontSize = 10.sp
              )
            )
          }
        }
      }
    }
  }
}
