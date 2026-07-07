package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
  primary = DesignTokens.Colors.PrimaryGold,
  secondary = DesignTokens.Colors.SecondaryGold,
  background = DesignTokens.Colors.Background,
  surface = DesignTokens.Colors.CardBackground,
  onPrimary = DesignTokens.Colors.Background,
  onSecondary = DesignTokens.Colors.Background,
  onBackground = DesignTokens.Colors.PrimaryText,
  onSurface = DesignTokens.Colors.PrimaryText,
  outline = DesignTokens.Colors.Divider
)

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = DarkColorScheme,
    typography = Typography,
    content = content
  )
}

