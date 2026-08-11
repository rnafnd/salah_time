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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
  sunAngle: Float, // 0 to 180, active progress along the current arc
  todayTimes: List<PrayerTimeItem>,
  nextPrayerName: String,
  countdown: String,
  isNight: Boolean,
  modifier: Modifier = Modifier
) {
  val density = LocalDensity.current

  // Smoothly animate the angle of the celestial marker
  val animatedAngle by animateFloatAsState(
    targetValue = if (sunAngle >= 0f) sunAngle else 0f,
    animationSpec = tween(durationMillis = DesignTokens.Animation.TransitionDurationMillis)
  )

  // Map prayer times into timeline items of the active arc (Day or Night)
  val activeLandmarks = if (!isNight) {
    todayTimes.filter { it.period != PrayerPeriod.ISHA && it.angle >= 0f }.map {
      val name = when (it.period) {
        PrayerPeriod.FAJR -> "Fajr"
        PrayerPeriod.SUNRISE -> "Sunrise"
        PrayerPeriod.DHUHR -> "Dhuhr"
        PrayerPeriod.ASR -> "Asr"
        PrayerPeriod.MAGHRIB -> "Maghrib"
        else -> ""
      }
      val displayTime = if (it.arcFormattedTime.isNotEmpty()) it.arcFormattedTime else it.formattedTime
      LandmarkUi(it.period, name, it.angle, displayTime, it.isActive)
    }
  } else {
    todayTimes.filter { (it.period == PrayerPeriod.MAGHRIB || it.period == PrayerPeriod.ISHA || it.period == PrayerPeriod.FAJR) && it.angle >= 0f }.map {
      val name = when (it.period) {
        PrayerPeriod.MAGHRIB -> "Maghrib"
        PrayerPeriod.ISHA -> "Isha"
        PrayerPeriod.FAJR -> "Fajr"
        else -> ""
      }
      val displayTime = if (it.arcFormattedTime.isNotEmpty()) it.arcFormattedTime else it.formattedTime
      LandmarkUi(it.period, name, it.angle, displayTime, it.isActive)
    }
  }

  // Accent colors based on whether it is daytime or nighttime
  val themeAccentColor = if (isNight) Color(0xFF8FA3FF) else DesignTokens.Colors.PrimaryGold
  val elapsedArcColor = if (isNight) Color(0xFF5A6DAE) else DesignTokens.Colors.PrimaryGold

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("sun_arc_view_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
    border = DesignTokens.CardStroke
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      
      // 1. HEADER ROW: Next Prayer details and State Icon
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "NEXT PRAYER",
            style = DesignTokens.Typography.Caption.copy(
              fontWeight = FontWeight.Bold,
              color = DesignTokens.Colors.SecondaryText.copy(alpha = 0.6f)
            ),
            fontSize = 10.sp
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = nextPrayerName.uppercase(),
              style = DesignTokens.Typography.SectionTitle.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = DesignTokens.Colors.PrimaryText
              )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .background(
                  color = themeAccentColor.copy(alpha = 0.12f),
                  shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(
                text = countdown,
                style = TextStyle(
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                  color = themeAccentColor
                ),
                modifier = Modifier.testTag("countdown_timer")
              )
            }
          }
        }
        
        // Circular icon container representing active cycle (Day/Night)
        Box(
          modifier = Modifier
            .size(36.dp)
            .background(
              color = themeAccentColor.copy(alpha = 0.08f),
              shape = RoundedCornerShape(50)
            )
            .border(
              width = 1.dp,
              color = themeAccentColor.copy(alpha = 0.2f),
              shape = RoundedCornerShape(50)
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (isNight) Icons.Outlined.Bedtime else Icons.Outlined.WbSunny,
            contentDescription = if (isNight) "Night Active" else "Day Active",
            tint = themeAccentColor,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // 2. MAIN AREA: Canvas with absolute positioned labels over it (Zero-Overlap & Anti-Clipping!)
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .height(180.dp) // Generous height for arc and labels
      ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val paddingHorizontal = with(density) { 32.dp.toPx() }
        val horizonY = heightPx - with(density) { 24.dp.toPx() }
        val arcCenterX = widthPx / 2f
        val arcRadius = (widthPx / 2f) - paddingHorizontal

        // A. Background & Arc Drawing
        Canvas(modifier = Modifier.fillMaxSize()) {
          // Subtle atmospheric ambient radial glow centered near the arc peak
          val skyGlowRadius = size.width * 1.0f
          val glowColor = if (isNight) {
            Color(0xFF1D2238).copy(alpha = 0.45f)
          } else {
            DesignTokens.Colors.PrimaryGold.copy(alpha = 0.12f)
          }
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(glowColor, glowColor.copy(alpha = 0.05f), Color.Transparent),
              center = Offset(arcCenterX, horizonY - arcRadius * 0.5f),
              radius = skyGlowRadius
            ),
            radius = skyGlowRadius,
            center = Offset(arcCenterX, horizonY - arcRadius * 0.5f)
          )

          // Stars rendering (Subtle and clean, only during nighttime)
          if (isNight) {
            val starColor = Color.White.copy(alpha = 0.35f)
            val starOffsets = listOf(
              Offset(arcCenterX - arcRadius * 0.7f, horizonY - arcRadius * 0.7f),
              Offset(arcCenterX + arcRadius * 0.65f, horizonY - arcRadius * 0.6f),
              Offset(arcCenterX - arcRadius * 0.25f, horizonY - arcRadius * 0.85f),
              Offset(arcCenterX + arcRadius * 0.3f, horizonY - arcRadius * 0.75f),
              Offset(arcCenterX - arcRadius * 0.5f, horizonY - arcRadius * 0.45f),
              Offset(arcCenterX + arcRadius * 0.8f, horizonY - arcRadius * 0.3f)
            )
            starOffsets.forEach { pt ->
              drawCircle(color = starColor, radius = 1.2f, center = pt)
            }
          }

          // Horizon line (Dashed, elegant grey line)
          drawLine(
            color = DesignTokens.Colors.Divider,
            start = Offset(paddingHorizontal / 2f, horizonY),
            end = Offset(widthPx - (paddingHorizontal / 2f), horizonY),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
          )

          // Base remaining arc path (Subtle, elegant dashed line)
          drawArc(
            color = DesignTokens.Colors.Divider.copy(alpha = 0.4f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(arcCenterX - arcRadius, horizonY - arcRadius),
            size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2),
            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
          )

          // Elapsed progress arc segment (Solid highlighted line representing time elapsed)
          drawArc(
            color = elapsedArcColor,
            startAngle = 180f,
            sweepAngle = animatedAngle,
            useCenter = false,
            topLeft = Offset(arcCenterX - arcRadius, horizonY - arcRadius),
            size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2),
            style = Stroke(width = 3.5f)
          )

          // Vertical dashed guide line from the celestial body straight down to the horizon
          val sunPoint = ArcGeometry.calculatePointOnArc(animatedAngle, arcCenterX, horizonY, arcRadius)
          val guideColor = if (isNight) Color(0xFF7F95E1).copy(alpha = 0.25f) else DesignTokens.Colors.SecondaryGold.copy(alpha = 0.35f)
          drawLine(
            color = guideColor,
            start = Offset(sunPoint.x, sunPoint.y),
            end = Offset(sunPoint.x, horizonY),
            strokeWidth = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
          )

          // Celestial Body rendering (Sun or Glowing Crescent Moon)
          if (isNight) {
            // Glowing crescent effect
            drawCircle(
              color = Color(0xFFC5D3FC),
              radius = 8.5f,
              center = Offset(sunPoint.x, sunPoint.y)
            )
            drawCircle(
              color = Color(0xFF7F95E1).copy(alpha = 0.2f),
              radius = 15f,
              center = Offset(sunPoint.x, sunPoint.y)
            )
            // Overlay crescent shadow matching the card background exactly
            drawCircle(
              color = DesignTokens.Colors.CardBackground,
              radius = 7.5f,
              center = Offset(sunPoint.x - 3f, sunPoint.y - 1.5f)
            )
          } else {
            // Radiant golden sun
            drawCircle(
              color = DesignTokens.Colors.PrimaryGold,
              radius = 8.5f,
              center = Offset(sunPoint.x, sunPoint.y)
            )
            drawCircle(
              color = DesignTokens.Colors.PrimaryGold.copy(alpha = 0.25f),
              radius = 15f,
              center = Offset(sunPoint.x, sunPoint.y)
            )
          }

          // Silent milestone dots drawn cleanly directly on the physical arc
          activeLandmarks.forEach { landmark ->
            val pt = ArcGeometry.calculatePointOnArc(landmark.angle, arcCenterX, horizonY, arcRadius)
            val isPassed = landmark.angle <= animatedAngle
            val dotColor = if (isPassed) elapsedArcColor else DesignTokens.Colors.Divider
            
            drawCircle(
              color = dotColor,
              radius = 5f,
              center = Offset(pt.x, pt.y)
            )
            drawCircle(
              color = DesignTokens.Colors.CardBackground,
              radius = 2.5f,
              center = Offset(pt.x, pt.y)
            )
          }
        }

        // B. Absolute Positioned Labels Over Landmark Coordinates (Zero-Overlap & Anti-Clipping!)
        activeLandmarks.forEach { landmark ->
          val pt = ArcGeometry.calculatePointOnArc(landmark.angle, arcCenterX, horizonY, arcRadius)
          val xDp = with(density) { pt.x.toDp() }
          val yDp = with(density) { pt.y.toDp() }

          // Define label box dimensions
          val labelWidth = 72.dp

          // Determine optimal alignment and offset to guarantee zero clipping or overlap
          val (offsetX, offsetY, alignment) = when {
            // Leftmost landmark (angle close to 0)
            landmark.angle < 15f -> {
              Triple(4.dp, -36.dp, Alignment.Start)
            }
            // Rightmost landmark (angle close to 180)
            landmark.angle > 165f -> {
              Triple(-76.dp, -36.dp, Alignment.End)
            }
            // Intermediate landmarks
            else -> {
              // Elevate Isha and Sunrise slightly more to avoid any proximity overlaps
              val yOffset = if (landmark.angle < 60f || landmark.angle > 120f) -54.dp else -46.dp
              Triple(-36.dp, yOffset, Alignment.CenterHorizontally)
            }
          }

          Column(
            modifier = Modifier
              .offset(x = xDp + offsetX, y = yDp + offsetY)
              .width(labelWidth),
            horizontalAlignment = alignment
          ) {
            // Label
            Text(
              text = landmark.name,
              style = DesignTokens.Typography.Caption.copy(
                fontWeight = if (landmark.isActive) FontWeight.Bold else FontWeight.Normal,
                color = if (landmark.isActive) themeAccentColor else DesignTokens.Colors.SecondaryText.copy(alpha = 0.7f)
              ),
              fontSize = 11.sp
            )
            // Time
            Text(
              text = landmark.formattedTime,
              style = DesignTokens.Typography.Caption.copy(
                fontWeight = if (landmark.isActive) FontWeight.Bold else FontWeight.Normal,
                color = if (landmark.isActive) themeAccentColor else DesignTokens.Colors.SecondaryText.copy(alpha = 0.5f)
              ),
              fontSize = 10.sp
            )
          }
        }
      }

      // 3. For Daytime, show Isha Night Indicator clearly off-arc in bottom corner as context
      if (!isNight) {
        val ishaTimeItem = todayTimes.find { it.period == PrayerPeriod.ISHA }
        val isIshaActive = ishaTimeItem?.isActive ?: false
        val ishaTimeText = ishaTimeItem?.formattedTime ?: ""

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Outlined.Bedtime,
            contentDescription = "Isha Night Marker",
            tint = if (isIshaActive) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText.copy(alpha = 0.4f),
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Isha at $ishaTimeText",
            style = DesignTokens.Typography.Caption.copy(
              color = if (isIshaActive) DesignTokens.Colors.PrimaryGold else DesignTokens.Colors.SecondaryText.copy(alpha = 0.5f),
              fontSize = 11.sp
            )
          )
        }
      }
    }
  }
}

private data class LandmarkUi(
  val period: PrayerPeriod,
  val name: String,
  val angle: Float,
  val formattedTime: String,
  val isActive: Boolean
)
