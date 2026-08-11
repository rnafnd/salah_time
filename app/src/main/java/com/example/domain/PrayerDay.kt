package com.example.domain

data class PrayerTimeItem(
  val period: PrayerPeriod,
  val formattedTime: String,
  val isActive: Boolean,
  val angle: Float = -1f,
  val arcFormattedTime: String = ""
)

data class PrayerDay(
  val currentPrayer: PrayerPeriod,
  val nextPrayer: PrayerPeriod,
  val countdown: String,
  val progress: Float, // 0f to 1f
  val sunAngle: Float, // angle on the arc, 0f to 180f
  val todayTimes: List<PrayerTimeItem>,
  val locationName: String,
  val dateLabel: String,
  val progressLabel: String,
  val isNight: Boolean = false
)
