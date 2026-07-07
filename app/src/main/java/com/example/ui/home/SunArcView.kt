package com.example.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ArcGeometry
import com.example.domain.PrayerPeriod
import com.example.domain.PrayerTimeItem
import com.example.ui.theme.DesignTokens

@Composable
fun SunArcView(
  sunAngle: Float, // 0 to 180, or -1 if nighttime
  todayTimes: List<PrayerTimeItem>,
  nextPrayerName: String,
  countdown: String,
  modifier: Modifier = Modifier
) {
  val density = LocalDensity.current

  // Animate the sun's angle smoothly
  val animatedAngle by animateFloatAsState(
    targetValue = if (sunAngle >= 0f) sunAngle else 0f,
    animationSpec = tween(durationMillis = DesignTokens.Animation.TransitionDurationMillis)
  )

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(260.dp)
      .testTag("sun_arc_view")
  ) {
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }

    // Position of arc base center: centered horizontally, aligned to horizon line
    val paddingHorizontal = with(density) { 36.dp.toPx() }
    val horizonY = heightPx - with(density) { 40.dp.toPx() }
    val arcCenterX = widthPx / 2f
    val arcRadius = (widthPx / 2f) - paddingHorizontal

    // Canvas drawing
    Canvas(modifier = Modifier.fillMaxSize()) {
      val centerOffset = Offset(arcCenterX, horizonY)

      // 1. Draw horizon line
      drawLine(
        color = DesignTokens.Colors.Divider,
        start = Offset(paddingHorizontal / 2f, horizonY),
        end = Offset(widthPx - (paddingHorizontal / 2f), horizonY),
        strokeWidth = 2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
      )

      // 2. Draw Arc Segments (Elapsed gold vs Remaining muted)
      if (sunAngle >= 0f) {
        // Elapsed Portion
        val elapsedSweep = animatedAngle
        drawArc(
          color = DesignTokens.Colors.PrimaryGold,
          startAngle = 180f,
          sweepAngle = elapsedSweep,
          useCenter = false,
          topLeft = Offset(arcCenterX - arcRadius, horizonY - arcRadius),
          size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2),
          style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
        )

        // Remaining Portion
        val remainingStart = 180f + animatedAngle
        val remainingSweep = 180f - animatedAngle
        drawArc(
          color = DesignTokens.Colors.Divider,
          startAngle = remainingStart,
          sweepAngle = remainingSweep,
          useCenter = false,
          topLeft = Offset(arcCenterX - arcRadius, horizonY - arcRadius),
          size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2),
          style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
        )

        // 3. Draw vertical dashed guide line from sun to horizon
        val sunPoint = ArcGeometry.calculatePointOnArc(animatedAngle, arcCenterX, horizonY, arcRadius)
        drawLine(
          color = DesignTokens.Colors.SecondaryGold.copy(alpha = 0.5f),
          start = Offset(sunPoint.x, sunPoint.y),
          end = Offset(sunPoint.x, horizonY),
          strokeWidth = 2f,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        )

        // 4. Draw glowing sun marker
        drawCircle(
          color = DesignTokens.Colors.PrimaryGold,
          radius = 10f,
          center = Offset(sunPoint.x, sunPoint.y)
        )
        drawCircle(
          color = DesignTokens.Colors.PrimaryGold.copy(alpha = 0.3f),
          radius = 18f,
          center = Offset(sunPoint.x, sunPoint.y)
        )
      } else {
        // Nighttime: entire arc is remaining / muted
        drawArc(
          color = DesignTokens.Colors.Divider,
          startAngle = 180f,
          sweepAngle = 180f,
          useCenter = false,
          topLeft = Offset(arcCenterX - arcRadius, horizonY - arcRadius),
          size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2),
          style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
        )
      }

      // Draw dots for landmarks
      listOf(0f, 45f, 90f, 135f, 180f).forEach { angle ->
        val pt = ArcGeometry.calculatePointOnArc(angle, arcCenterX, horizonY, arcRadius)
        drawCircle(
          color = DesignTokens.Colors.Divider,
          radius = 5f,
          center = Offset(pt.x, pt.y)
        )
      }
    }

    // Overlay standard Compose Text for the Landmark labels (making it perfectly responsive and SP-scalable)
    val landmarks = listOf(
      LandmarkUi(PrayerPeriod.FAJR, "Fajr", 0f),
      LandmarkUi(PrayerPeriod.SUNRISE, "Sunrise", 45f),
      LandmarkUi(PrayerPeriod.DHUHR, "Dhuhr", 90f),
      LandmarkUi(PrayerPeriod.ASR, "Asr", 135f),
      LandmarkUi(PrayerPeriod.MAGHRIB, "Maghrib", 180f)
    )

    landmarks.forEach { landmark ->
      val pt = ArcGeometry.calculatePointOnArc(landmark.angle, arcCenterX, horizonY, arcRadius)
      val timeItem = todayTimes.find { it.period == landmark.period }
      val timeText = timeItem?.formattedTime ?: ""
      val isCurrent = timeItem?.isActive ?: false

      val xDp = with(density) { pt.x.toDp() }
      val yDp = with(density) { pt.y.toDp() }

      Column(
        modifier = Modifier
          .offset(
            x = xDp - 50.dp, // Center the box horizontally over the point
            y = yDp - 60.dp  // Position above the arc horizon point
          )
          .width(100.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        if (landmark.period == PrayerPeriod.DHUHR) {
          Icon(
            imageVector = Icons.Outlined.WbSunny,
            contentDescription = null,
            tint = if (isCurrent) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.height(2.dp))
        }

        Text(
          text = landmark.name,
          style = DesignTokens.Typography.Caption.copy(
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isCurrent) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText
          ),
          fontSize = 11.sp
        )
        Text(
          text = timeText,
          style = DesignTokens.Typography.Caption.copy(
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = if (isCurrent) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText
          ),
          fontSize = 10.sp
        )
      }
    }

    // Isha indicator - off-arc night representation (grows below the horizon)
    val ishaTimeItem = todayTimes.find { it.period == PrayerPeriod.ISHA }
    val isIshaActive = ishaTimeItem?.isActive ?: false
    val ishaTimeText = ishaTimeItem?.formattedTime ?: ""

    Column(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 16.dp, bottom = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = Icons.Outlined.Bedtime,
        contentDescription = "Isha Night Marker",
        tint = if (isIshaActive) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "Isha",
        style = DesignTokens.Typography.Caption.copy(
          fontWeight = if (isIshaActive) FontWeight.Bold else FontWeight.Normal,
          color = if (isIshaActive) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText
        )
      )
      Text(
        text = ishaTimeText,
        style = DesignTokens.Typography.Caption.copy(
          fontWeight = if (isIshaActive) FontWeight.Bold else FontWeight.Normal,
          color = if (isIshaActive) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText
        )
      )
    }

    // NEXT PRAYER overlay card in the center of the arc dome
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 56.dp) // Aligns perfectly right above the dashed horizon line
        .background(
          color = Color(0xFF0F0E13).copy(alpha = 0.85f),
          shape = RoundedCornerShape(16.dp)
        )
        .border(
          width = 1.dp,
          color = DesignTokens.Colors.Divider.copy(alpha = 0.4f),
          shape = RoundedCornerShape(16.dp)
        )
        .padding(horizontal = 20.dp, vertical = 12.dp),
      contentAlignment = Alignment.Center
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "NEXT PRAYER",
          style = DesignTokens.Typography.Caption.copy(
            fontWeight = FontWeight.Bold,
            color = Color(0xFF6B6A70)
          ),
          fontSize = 10.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = nextPrayerName,
          style = DesignTokens.Typography.SectionTitle.copy(
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp
          ),
          color = DesignTokens.Colors.PrimaryText
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = countdown,
          style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = DesignTokens.Colors.PrimaryGold
          ),
          modifier = Modifier.testTag("countdown_timer")
        )
      }
    }
  }
}

private data class LandmarkUi(
  val period: PrayerPeriod,
  val name: String,
  val angle: Float
)
