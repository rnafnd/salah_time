package com.example.domain

import com.batoulapps.adhan.PrayerTimes
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class PrayerCalculator {

  fun calculatePrayerDay(
    yesterdayTimes: PrayerTimes,
    todayTimes: PrayerTimes,
    tomorrowTimes: PrayerTimes,
    now: Instant,
    timeZone: TimeZone,
    locationName: String,
    is24Hour: Boolean
  ): PrayerDay {
    val tNow = now.toEpochMilliseconds()

    // Extract all milestones as epochs
    val yFajr = yesterdayTimes.fajr.time
    val ySunrise = yesterdayTimes.sunrise.time
    val yDhuhr = yesterdayTimes.dhuhr.time
    val yAsr = yesterdayTimes.asr.time
    val yMaghrib = yesterdayTimes.maghrib.time
    val yIsha = yesterdayTimes.isha.time

    val tFajr = todayTimes.fajr.time
    val tSunrise = todayTimes.sunrise.time
    val tDhuhr = todayTimes.dhuhr.time
    val tAsr = todayTimes.asr.time
    val tMaghrib = todayTimes.maghrib.time
    val tIsha = todayTimes.isha.time

    val mFajr = tomorrowTimes.fajr.time
    val mSunrise = tomorrowTimes.sunrise.time

    // We build chronological intervals spanning yesterday's Fajr to tomorrow's Sunrise
    val milestones = listOf(
      Milestone(yFajr, PrayerPeriod.FAJR, "Fajr"),
      Milestone(ySunrise, PrayerPeriod.SUNRISE, "Sunrise"),
      Milestone(yDhuhr, PrayerPeriod.DHUHR, "Dhuhr"),
      Milestone(yAsr, PrayerPeriod.ASR, "Asr"),
      Milestone(yMaghrib, PrayerPeriod.MAGHRIB, "Maghrib"),
      Milestone(yIsha, PrayerPeriod.ISHA, "Isha"),
      Milestone(tFajr, PrayerPeriod.FAJR, "Fajr"),
      Milestone(tSunrise, PrayerPeriod.SUNRISE, "Sunrise"),
      Milestone(tDhuhr, PrayerPeriod.DHUHR, "Dhuhr"),
      Milestone(tAsr, PrayerPeriod.ASR, "Asr"),
      Milestone(tMaghrib, PrayerPeriod.MAGHRIB, "Maghrib"),
      Milestone(tIsha, PrayerPeriod.ISHA, "Isha"),
      Milestone(mFajr, PrayerPeriod.FAJR, "Fajr"),
      Milestone(mSunrise, PrayerPeriod.SUNRISE, "Sunrise")
    )

    // Find where the current time falls
    var activeIndex = -1
    for (i in 0 until milestones.size - 1) {
      if (tNow >= milestones[i].epochMs && tNow < milestones[i + 1].epochMs) {
        activeIndex = i
        break
      }
    }

    // Default fallbacks if out of bounds
    val currentMilestone = if (activeIndex != -1) milestones[activeIndex] else milestones[6] // Default today's Fajr
    val nextMilestone = if (activeIndex != -1) milestones[activeIndex + 1] else milestones[7]

    val currentPrayer = currentMilestone.period
    val nextPrayer = nextMilestone.period

    // Compute progress within current period
    val periodDuration = nextMilestone.epochMs - currentMilestone.epochMs
    val elapsedInPeriod = tNow - currentMilestone.epochMs
    val progress = if (periodDuration > 0) {
      (elapsedInPeriod.toDouble() / periodDuration.toDouble()).coerceIn(0.0, 1.0).toFloat()
    } else {
      0f
    }

    // Countdown to next milestone
    val millisecondsLeft = (nextMilestone.epochMs - tNow).coerceAtLeast(0L)
    val secondsLeft = millisecondsLeft / 1000
    val h = secondsLeft / 3600
    val m = (secondsLeft % 3600) / 60
    val countdown = if (h > 0) {
      String.format(Locale.US, "%dh %02dm", h, m)
    } else {
      String.format(Locale.US, "%dm", m)
    }

    // Calculate Sun Arc progress and isNight (either Fajr to Maghrib, or Maghrib to next Fajr)
    val isNight = tNow < tFajr || tNow >= tMaghrib

    val activeSunAngle = if (!isNight) {
      val daylightDuration = tMaghrib - tFajr
      val elapsedDaylight = tNow - tFajr
      val daylightRatio = elapsedDaylight.toDouble() / daylightDuration.toDouble()
      (daylightRatio * 180.0).toFloat().coerceIn(0f, 180f)
    } else {
      if (tNow < tFajr) {
        val nightDuration = tFajr - yMaghrib
        val elapsedNight = tNow - yMaghrib
        val nightRatio = elapsedNight.toDouble() / nightDuration.toDouble()
        (nightRatio * 180.0).toFloat().coerceIn(0f, 180f)
      } else {
        val nightDuration = mFajr - tMaghrib
        val elapsedNight = tNow - tMaghrib
        val nightRatio = elapsedNight.toDouble() / nightDuration.toDouble()
        (nightRatio * 180.0).toFloat().coerceIn(0f, 180f)
      }
    }

    // Calculate landmark angles and arc-specific times for the active arc
    val fajrAngle: Float
    val sunriseAngle: Float
    val dhuhrAngle: Float
    val asrAngle: Float
    val maghribAngle: Float
    val ishaAngle: Float

    val fajrArcTime: String
    val sunriseArcTime: String
    val dhuhrArcTime: String
    val asrArcTime: String
    val maghribArcTime: String
    val ishaArcTime: String

    if (!isNight) {
      val daylightDuration = (tMaghrib - tFajr).toDouble()
      fajrAngle = 0f
      sunriseAngle = if (daylightDuration > 0) (((tSunrise - tFajr).toDouble() / daylightDuration) * 180.0).toFloat().coerceIn(0f, 180f) else 45f
      dhuhrAngle = if (daylightDuration > 0) (((tDhuhr - tFajr).toDouble() / daylightDuration) * 180.0).toFloat().coerceIn(0f, 180f) else 90f
      asrAngle = if (daylightDuration > 0) (((tAsr - tFajr).toDouble() / daylightDuration) * 180.0).toFloat().coerceIn(0f, 180f) else 135f
      maghribAngle = 180f
      ishaAngle = -1f

      fajrArcTime = formatTime(todayTimes.fajr, timeZone, is24Hour)
      sunriseArcTime = formatTime(todayTimes.sunrise, timeZone, is24Hour)
      dhuhrArcTime = formatTime(todayTimes.dhuhr, timeZone, is24Hour)
      asrArcTime = formatTime(todayTimes.asr, timeZone, is24Hour)
      maghribArcTime = formatTime(todayTimes.maghrib, timeZone, is24Hour)
      ishaArcTime = formatTime(todayTimes.isha, timeZone, is24Hour)
    } else {
      if (tNow < tFajr) {
        val nightDuration = (tFajr - yMaghrib).toDouble()
        maghribAngle = 0f
        ishaAngle = if (nightDuration > 0) (((yIsha - yMaghrib).toDouble() / nightDuration) * 180.0).toFloat().coerceIn(0f, 180f) else 45f
        fajrAngle = 180f
        sunriseAngle = -1f
        dhuhrAngle = -1f
        asrAngle = -1f

        maghribArcTime = formatTime(yesterdayTimes.maghrib, timeZone, is24Hour)
        ishaArcTime = formatTime(yesterdayTimes.isha, timeZone, is24Hour)
        fajrArcTime = formatTime(todayTimes.fajr, timeZone, is24Hour)
        sunriseArcTime = ""
        dhuhrArcTime = ""
        asrArcTime = ""
      } else {
        val nightDuration = (mFajr - tMaghrib).toDouble()
        maghribAngle = 0f
        ishaAngle = if (nightDuration > 0) (((tIsha - tMaghrib).toDouble() / nightDuration) * 180.0).toFloat().coerceIn(0f, 180f) else 45f
        fajrAngle = 180f
        sunriseAngle = -1f
        dhuhrAngle = -1f
        asrAngle = -1f

        maghribArcTime = formatTime(todayTimes.maghrib, timeZone, is24Hour)
        ishaArcTime = formatTime(todayTimes.isha, timeZone, is24Hour)
        fajrArcTime = formatTime(tomorrowTimes.fajr, timeZone, is24Hour)
        sunriseArcTime = ""
        dhuhrArcTime = ""
        asrArcTime = ""
      }
    }

    // Map today's prayer times for the list
    val todayTimesList = listOf(
      PrayerTimeItem(PrayerPeriod.FAJR, formatTime(todayTimes.fajr, timeZone, is24Hour), currentPrayer == PrayerPeriod.FAJR, fajrAngle, fajrArcTime),
      PrayerTimeItem(PrayerPeriod.SUNRISE, formatTime(todayTimes.sunrise, timeZone, is24Hour), currentPrayer == PrayerPeriod.SUNRISE, sunriseAngle, sunriseArcTime),
      PrayerTimeItem(PrayerPeriod.DHUHR, formatTime(todayTimes.dhuhr, timeZone, is24Hour), currentPrayer == PrayerPeriod.DHUHR, dhuhrAngle, dhuhrArcTime),
      PrayerTimeItem(PrayerPeriod.ASR, formatTime(todayTimes.asr, timeZone, is24Hour), currentPrayer == PrayerPeriod.ASR, asrAngle, asrArcTime),
      PrayerTimeItem(PrayerPeriod.MAGHRIB, formatTime(todayTimes.maghrib, timeZone, is24Hour), currentPrayer == PrayerPeriod.MAGHRIB, maghribAngle, maghribArcTime),
      PrayerTimeItem(PrayerPeriod.ISHA, formatTime(todayTimes.isha, timeZone, is24Hour), currentPrayer == PrayerPeriod.ISHA, ishaAngle, ishaArcTime)
    )

    // Generate date labels
    val localDateTime = now.toLocalDateTime(timeZone)
    val javaDate = java.time.LocalDate.of(localDateTime.year, localDateTime.monthNumber, localDateTime.dayOfMonth)
    
    // Calculate Hijri date
    val hijriDateStr = try {
      val hijrahDate = HijrahDate.from(javaDate)
      val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.US)
      "${formatter.format(hijrahDate)} AH"
    } catch (e: Exception) {
      ""
    }

    val dayOfWeekName = javaDate.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.US)
    val gregorianDateStr = "$dayOfWeekName, ${javaDate.dayOfMonth} ${javaDate.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.US)} ${javaDate.year}"
    val dateLabel = if (hijriDateStr.isNotEmpty()) "$hijriDateStr • $gregorianDateStr" else gregorianDateStr

    val progressPercent = (progress * 100).toInt()
    val progressLabel = "You are $progressPercent% through the time between ${currentMilestone.name} and ${nextMilestone.name}"

    return PrayerDay(
      currentPrayer = currentPrayer,
      nextPrayer = nextPrayer,
      countdown = countdown,
      progress = progress,
      sunAngle = activeSunAngle,
      todayTimes = todayTimesList,
      locationName = locationName,
      dateLabel = dateLabel,
      progressLabel = progressLabel,
      isNight = isNight
    )
  }

  private fun formatTime(date: java.util.Date, timeZone: TimeZone, is24Hour: Boolean): String {
    val instant = Instant.fromEpochMilliseconds(date.time)
    val localDateTime = instant.toLocalDateTime(timeZone)
    val hour = localDateTime.hour
    val minute = localDateTime.minute
    return if (is24Hour) {
      String.format(Locale.US, "%02d:%02d", hour, minute)
    } else {
      val amPm = if (hour >= 12) "PM" else "AM"
      val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
      }
      String.format(Locale.US, "%d:%02d %s", displayHour, minute, amPm)
    }
  }

  private data class Milestone(
    val epochMs: Long,
    val period: PrayerPeriod,
    val name: String
  )
}
