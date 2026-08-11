package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.notifications.AdhanNotificationScheduler
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.DesignTokens
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private lateinit var homeViewModel: HomeViewModel
  private lateinit var settingsViewModel: SettingsViewModel

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    homeViewModel = HomeViewModel(applicationContext)
    settingsViewModel = SettingsViewModel(applicationContext)

    // Schedule exact alarms on startup
    lifecycleScope.launch {
      try {
        AdhanNotificationScheduler.scheduleAlarms(applicationContext)
      } catch (e: Exception) {
        // Ignore or log
      }
    }

    val settings = com.example.data.SettingsDataStore(applicationContext)

    setContent {
      val languageState by settings.languageFlow.collectAsState(initial = "device")
      com.example.ui.LocaleWrapper(language = languageState) {
        MyApplicationTheme {
          var currentScreen by remember { mutableStateOf("home") }

          Scaffold(
            bottomBar = {
              NavigationBar(
                containerColor = DesignTokens.Colors.CardBackground,
                tonalElevation = 8.dp
              ) {
                NavigationBarItem(
                  selected = currentScreen == "home",
                  onClick = { currentScreen = "home" },
                  icon = {
                    Icon(
                      imageVector = if (currentScreen == "home") Icons.Filled.Home else Icons.Outlined.Home,
                      contentDescription = stringResource(R.string.tab_home)
                    )
                  },
                  label = {
                    Text(
                      text = stringResource(R.string.tab_home),
                      style = DesignTokens.Typography.Caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                  },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DesignTokens.Colors.Background,
                    selectedTextColor = DesignTokens.Colors.PrimaryGold,
                    unselectedIconColor = DesignTokens.Colors.SecondaryText,
                    unselectedTextColor = DesignTokens.Colors.SecondaryText,
                    indicatorColor = DesignTokens.Colors.PrimaryGold
                  )
                )

                NavigationBarItem(
                  selected = currentScreen == "summary",
                  onClick = { currentScreen = "summary" },
                  icon = {
                    Icon(
                      imageVector = if (currentScreen == "summary") Icons.Filled.BarChart else Icons.Outlined.BarChart,
                      contentDescription = stringResource(R.string.tab_summary)
                    )
                  },
                  label = {
                    Text(
                      text = stringResource(R.string.tab_summary),
                      style = DesignTokens.Typography.Caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                  },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DesignTokens.Colors.Background,
                    selectedTextColor = DesignTokens.Colors.PrimaryGold,
                    unselectedIconColor = DesignTokens.Colors.SecondaryText,
                    unselectedTextColor = DesignTokens.Colors.SecondaryText,
                    indicatorColor = DesignTokens.Colors.PrimaryGold
                  )
                )

                NavigationBarItem(
                  selected = currentScreen == "settings",
                  onClick = { currentScreen = "settings" },
                  icon = {
                    Icon(
                      imageVector = if (currentScreen == "settings") Icons.Filled.Settings else Icons.Outlined.Settings,
                      contentDescription = stringResource(R.string.tab_settings)
                    )
                  },
                  label = {
                    Text(
                      text = stringResource(R.string.tab_settings),
                      style = DesignTokens.Typography.Caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                  },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DesignTokens.Colors.Background,
                    selectedTextColor = DesignTokens.Colors.PrimaryGold,
                    unselectedIconColor = DesignTokens.Colors.SecondaryText,
                    unselectedTextColor = DesignTokens.Colors.SecondaryText,
                    indicatorColor = DesignTokens.Colors.PrimaryGold
                  )
                )
              }
            }
          ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
              Crossfade(
                targetState = currentScreen,
                animationSpec = tween(DesignTokens.Animation.TransitionDurationMillis),
                label = "ScreenTransition"
              ) { screen ->
                when (screen) {
                  "home" -> HomeScreen(
                    viewModel = homeViewModel,
                    onNavigateToSettings = { currentScreen = "settings" },
                    modifier = Modifier.fillMaxSize()
                  )
                  "summary" -> com.example.ui.summary.SummaryScreen(
                    viewModel = homeViewModel,
                    modifier = Modifier.fillMaxSize()
                  )
                  "settings" -> SettingsScreen(
                    viewModel = settingsViewModel,
                    onNavigateBack = {
                      currentScreen = "home"
                      // When settings are closed, update alarms in case they changed
                      lifecycleScope.launch {
                        AdhanNotificationScheduler.scheduleAlarms(applicationContext)
                      }
                    },
                    modifier = Modifier.fillMaxSize()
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

