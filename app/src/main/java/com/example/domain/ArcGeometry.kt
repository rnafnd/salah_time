package com.example.domain

import kotlin.math.cos
import kotlin.math.sin

data class ArcPoint(val x: Float, val y: Float)

object ArcGeometry {

  /**
   * Calculates the coordinates of a point on the sun arc.
   * @param angleInDegrees progressive progress along daylight path from 0f (Fajr/left) to 180f (Maghrib/right).
   * @param centerX center X of the arc base.
   * @param centerY center Y of the arc base.
   * @param radius radius of the arc.
   */
  fun calculatePointOnArc(
    angleInDegrees: Float,
    centerX: Float,
    centerY: Float,
    radius: Float
  ): ArcPoint {
    // 0 degrees progress (Fajr) maps to polar 180 degrees (left side)
    // 180 degrees progress (Maghrib) maps to polar 0 degrees (right side)
    val polarAngleDegrees = 180f - angleInDegrees.coerceIn(0f, 180f)
    val polarAngleRad = Math.toRadians(polarAngleDegrees.toDouble())

    val x = centerX + radius * cos(polarAngleRad).toFloat()
    val y = centerY - radius * sin(polarAngleRad).toFloat()

    return ArcPoint(x, y)
  }

  /**
   * Return predefined angles along the arc for major daylight events:
   * Fajr = 0 degrees
   * Sunrise = ~30 degrees
   * Dhuhr = 90 degrees
   * Asr = ~135 degrees
   * Maghrib = 180 degrees
   * These are standard visual representation landmarks along our day arc.
   */
  fun getLandmarkAngle(period: PrayerPeriod): Float? {
    return when (period) {
      PrayerPeriod.FAJR -> 0f
      PrayerPeriod.SUNRISE -> 45f
      PrayerPeriod.DHUHR -> 90f
      PrayerPeriod.ASR -> 135f
      PrayerPeriod.MAGHRIB -> 180f
      else -> null // Isha and Night are off-arc
    }
  }
}
