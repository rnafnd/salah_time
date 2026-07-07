package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object DesignTokens {
  object Spacing {
    val None = 0.dp
    val Tiny = 4.dp
    val Small = 8.dp
    val Normal = 12.dp
    val Medium = 16.dp
    val Large = 20.dp
    val ExtraLarge = 24.dp
    val Huge = 32.dp
    val Giant = 48.dp
  }

  object Radius {
    val None = 0.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Large = 20.dp
    val Full = 99.dp
  }

  object Colors {
    val Background = Color(0xFF000000) // AMOLED Black
    val PrimaryGold = Color(0xFFF5C35B) // Elapsed arc, sun marker, accent
    val SecondaryGold = Color(0xFFD9A93A) // Pressed states, sub accents
    val PrimaryText = Color(0xFFF7F7F7) // Headlines, countdown
    val SecondaryText = Color(0xFFA5A5A5) // Supporting labels, secondary text
    val Success = Color(0xFF57C785) // Confirmations
    val Warning = Color(0xFFF6B73C) // Alerts
    val Divider = Color(0xFF222222) // Borders, lines
    val CardBackground = Color(0xFF0E0E0E) // Premium dark background
  }

  val CardStroke = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF2E2E2E))

  object Animation {
    // Premium calm animations: slow, natural, no bounce
    val CalmSpec = spring<Float>(
      dampingRatio = Spring.DampingRatioNoBouncy,
      stiffness = Spring.StiffnessLow
    )
    val TransitionDurationMillis = 400
  }

  object Typography {
    val Countdown = TextStyle(
      fontFamily = FontFamily.SansSerif,
      fontWeight = FontWeight.Black,
      fontSize = 56.sp,
      lineHeight = 64.sp,
      letterSpacing = (-1.5).sp,
      color = Colors.PrimaryText
    )
    val CurrentPrayerHeader = TextStyle(
      fontFamily = FontFamily.SansSerif,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 32.sp,
      lineHeight = 40.sp,
      letterSpacing = (-0.5).sp,
      color = Colors.PrimaryGold
    )
    val SectionTitle = TextStyle(
      fontFamily = FontFamily.SansSerif,
      fontWeight = FontWeight.Bold,
      fontSize = 18.sp,
      lineHeight = 26.sp,
      color = Colors.PrimaryText
    )
    val Body = TextStyle(
      fontFamily = FontFamily.SansSerif,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = 20.sp,
      color = Colors.SecondaryText
    )
    val Caption = TextStyle(
      fontFamily = FontFamily.Monospace,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      lineHeight = 15.sp,
      letterSpacing = 0.8.sp,
      color = Colors.SecondaryText
    )
  }
}
