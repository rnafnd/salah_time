package com.example.widget

import android.graphics.*
import com.example.domain.ArcGeometry
import com.example.domain.PrayerPeriod
import com.example.domain.PrayerTimeItem

object ArcBitmapRenderer {

  fun renderArcToBitmap(
    sunAngle: Float,
    todayTimes: List<PrayerTimeItem>,
    width: Int,
    height: Int
  ): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Clear background to matches CardBackground (#0E0E0E) or transparent
    canvas.drawColor(Color.parseColor("#0E0E0E"))

    val density = 2f // assumed scale
    val paddingHorizontal = 36f * density
    val horizonY = height - (30f * density)
    val arcCenterX = width / 2f
    val arcRadius = (width / 2f) - paddingHorizontal

    // 1. Setup Paints
    val horizonPaint = Paint().apply {
      color = Color.parseColor("#222222")
      strokeWidth = 2f * density
      style = Paint.Style.STROKE
      pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    val elapsedPaint = Paint().apply {
      color = Color.parseColor("#F5C35B") // Primary gold
      strokeWidth = 4f * density
      style = Paint.Style.STROKE
      pathEffect = DashPathEffect(floatArrayOf(15f, 15f), 0f)
      isAntiAlias = true
    }

    val remainingPaint = Paint().apply {
      color = Color.parseColor("#222222") // Divider grey
      strokeWidth = 4f * density
      style = Paint.Style.STROKE
      pathEffect = DashPathEffect(floatArrayOf(15f, 15f), 0f)
      isAntiAlias = true
    }

    val guidePaint = Paint().apply {
      color = Color.parseColor("#D9A93A") // Secondary gold with alpha
      alpha = 100
      strokeWidth = 2f * density
      style = Paint.Style.STROKE
      pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
    }

    val sunPaint = Paint().apply {
      color = Color.parseColor("#F5C35B")
      style = Paint.Style.FILL
      isAntiAlias = true
    }

    val sunGlowPaint = Paint().apply {
      color = Color.parseColor("#F5C35B")
      alpha = 76 // ~30% alpha
      style = Paint.Style.FILL
      isAntiAlias = true
    }

    val dotPaint = Paint().apply {
      color = Color.parseColor("#222222")
      style = Paint.Style.FILL
      isAntiAlias = true
    }

    val textPaint = Paint().apply {
      color = Color.parseColor("#A5A5A5") // SecondaryText
      textSize = 9f * density
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      isAntiAlias = true
    }

    val activeTextPaint = Paint().apply {
      color = Color.parseColor("#F5C35B") // PrimaryGold
      textSize = 9f * density
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      isAntiAlias = true
    }

    // 2. Draw Horizon Line
    canvas.drawLine(paddingHorizontal / 2f, horizonY, width - (paddingHorizontal / 2f), horizonY, horizonPaint)

    // 3. Draw Semicircle Arcs
    val rectF = RectF(arcCenterX - arcRadius, horizonY - arcRadius, arcCenterX + arcRadius, horizonY + arcRadius)
    if (sunAngle >= 0f) {
      // Elapsed part (start is left side: 180 degrees, sweep negative to go clockwise/up)
      canvas.drawArc(rectF, 180f, -sunAngle, false, elapsedPaint)
      // Remaining part
      canvas.drawArc(rectF, 180f - sunAngle, -(180f - sunAngle), false, remainingPaint)

      // Draw dashed guide line and sun
      val sunPt = ArcGeometry.calculatePointOnArc(sunAngle, arcCenterX, horizonY, arcRadius)
      canvas.drawLine(sunPt.x, sunPt.y, sunPt.x, horizonY, guidePaint)
      canvas.drawCircle(sunPt.x, sunPt.y, 14f, sunGlowPaint)
      canvas.drawCircle(sunPt.x, sunPt.y, 8f, sunPaint)
    } else {
      // Complete arc is remaining / night
      canvas.drawArc(rectF, 180f, -180f, false, remainingPaint)
    }

    // 4. Draw Landmark dots & text labels
    val landmarks = listOf(
      LandmarkItem(PrayerPeriod.FAJR, "Fajr", 0f),
      LandmarkItem(PrayerPeriod.SUNRISE, "Sunrise", 45f),
      LandmarkItem(PrayerPeriod.DHUHR, "Dhuhr", 90f),
      LandmarkItem(PrayerPeriod.ASR, "Asr", 135f),
      LandmarkItem(PrayerPeriod.MAGHRIB, "Maghrib", 180f)
    )

    landmarks.forEach { landmark ->
      val pt = ArcGeometry.calculatePointOnArc(landmark.angle, arcCenterX, horizonY, arcRadius)
      canvas.drawCircle(pt.x, pt.y, 4f, dotPaint)

      val timeItem = todayTimes.find { it.period == landmark.period }
      val timeStr = timeItem?.formattedTime ?: ""
      val isCurrent = timeItem?.isActive ?: false

      val paintToUse = if (isCurrent) activeTextPaint else textPaint

      // Position text above the dots
      canvas.drawText(landmark.name, pt.x, pt.y - (18f * density), paintToUse)
      canvas.drawText(timeStr, pt.x, pt.y - (7f * density), paintToUse)
    }

    return bitmap
  }

  private data class LandmarkItem(val period: PrayerPeriod, val name: String, val angle: Float)
}
