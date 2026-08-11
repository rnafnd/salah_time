package com.example.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import com.example.R
import com.example.location.CityPickerDialog
import com.example.ui.theme.DesignTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val calculationMethod by viewModel.calculationMethod.collectAsState()
  val madhab by viewModel.madhab.collectAsState()
  val is24Hour by viewModel.is24Hour.collectAsState()
  val locationSource by viewModel.locationSource.collectAsState()
  val cityName by viewModel.cityName.collectAsState()
  val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
  val languageState by viewModel.language.collectAsState()

  val fajrNotifEnabled by viewModel.fajrNotifEnabled.collectAsState()
  val dhuhrNotifEnabled by viewModel.dhuhrNotifEnabled.collectAsState()
  val asrNotifEnabled by viewModel.asrNotifEnabled.collectAsState()
  val maghribNotifEnabled by viewModel.maghribNotifEnabled.collectAsState()
  val ishaNotifEnabled by viewModel.ishaNotifEnabled.collectAsState()

  var showCityPicker by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            stringResource(R.string.settings_title),
            style = DesignTokens.Typography.SectionTitle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
            color = DesignTokens.Colors.PrimaryText
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.testTag("settings_back_button")
          ) {
            Icon(
              imageVector = Icons.Default.ArrowBack,
              contentDescription = "Navigate Back",
              tint = DesignTokens.Colors.PrimaryText
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = DesignTokens.Colors.Background
        )
      )
    },
    containerColor = DesignTokens.Colors.Background,
    modifier = modifier.testTag("settings_screen")
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = DesignTokens.Spacing.Medium)
        .verticalScroll(rememberScrollState())
    ) {
      Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

      // Section: Location Settings
      SettingsSectionHeader(stringResource(R.string.location_settings).uppercase())
      SettingsCard {
        // Source Selector
        SettingsRow(
          title = stringResource(R.string.use_gps),
          subtitle = if (locationSource == "auto") "Automatic GPS detection" else "Manual city selection",
          icon = Icons.Outlined.MyLocation
        ) {
          Switch(
            checked = locationSource == "auto",
            onCheckedChange = { isAuto ->
              viewModel.setLocationSource(if (isAuto) "auto" else "manual")
            },
            modifier = Modifier.testTag("location_source_switch"),
            colors = SwitchDefaults.colors(
              checkedThumbColor = DesignTokens.Colors.PrimaryGold,
              checkedTrackColor = DesignTokens.Colors.SecondaryGold.copy(alpha = 0.5f),
              uncheckedThumbColor = DesignTokens.Colors.SecondaryText,
              uncheckedTrackColor = DesignTokens.Colors.Divider
            )
          )
        }

        if (locationSource == "manual") {
          Divider(color = DesignTokens.Colors.Divider, thickness = 1.dp)

          // Clickable Row to Trigger Dialog
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { showCityPicker = true }
              .testTag("select_city_row")
              .padding(DesignTokens.Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Outlined.Place,
              contentDescription = null,
              tint = DesignTokens.Colors.PrimaryGold,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.Medium))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                stringResource(R.string.search_city),
                style = DesignTokens.Typography.Body.copy(fontWeight = FontWeight.Medium),
                color = DesignTokens.Colors.PrimaryText
              )
              Text(
                cityName,
                style = DesignTokens.Typography.Caption,
                color = DesignTokens.Colors.SecondaryText
              )
            }
            Icon(
              imageVector = Icons.Outlined.ChevronRight,
              contentDescription = null,
              tint = DesignTokens.Colors.SecondaryText,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(DesignTokens.Spacing.Medium))

      // Section: Prayer Configurations
      SettingsSectionHeader("PRAYER CONVENTIONS")
      SettingsCard {
        // Calculation Method Selector
        Column(modifier = Modifier.padding(DesignTokens.Spacing.Medium)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Calculate,
              contentDescription = null,
              tint = DesignTokens.Colors.PrimaryGold,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.Medium))
            Text(
              stringResource(R.string.calculation_method),
              style = DesignTokens.Typography.Body.copy(fontWeight = FontWeight.Medium),
              color = DesignTokens.Colors.PrimaryText
            )
          }
          Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

          val methods = listOf(
            CalculationMethod.UMM_AL_QURA to "Umm al-Qura (KSA)",
            CalculationMethod.MUSLIM_WORLD_LEAGUE to "Muslim World League",
            CalculationMethod.EGYPTIAN to "Egyptian General Authority",
            CalculationMethod.KARACHI to "University of Karachi",
            CalculationMethod.NORTH_AMERICA to "ISNA (North America)"
          )

          methods.forEach { (m, label) ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.setCalculationMethod(m) }
                .testTag("calc_method_${m.name.lowercase()}")
                .padding(vertical = DesignTokens.Spacing.Tiny),
              verticalAlignment = Alignment.CenterVertically
            ) {
              RadioButton(
                selected = calculationMethod == m,
                onClick = { viewModel.setCalculationMethod(m) },
                colors = RadioButtonDefaults.colors(selectedColor = DesignTokens.Colors.PrimaryGold)
              )
              Text(
                text = label,
                style = DesignTokens.Typography.Body,
                color = if (calculationMethod == m) DesignTokens.Colors.PrimaryText else DesignTokens.Colors.SecondaryText
              )
            }
          }
        }

        Divider(color = DesignTokens.Colors.Divider, thickness = 1.dp)

        // Asr Shadow Madhab Selector
        Column(modifier = Modifier.padding(DesignTokens.Spacing.Medium)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.CompareArrows,
              contentDescription = null,
              tint = DesignTokens.Colors.PrimaryGold,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.Medium))
            Text(
              stringResource(R.string.madhab),
              style = DesignTokens.Typography.Body.copy(fontWeight = FontWeight.Medium),
              color = DesignTokens.Colors.PrimaryText
            )
          }
          Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

          val madhabs = listOf(
            Madhab.SHAFI to "Standard (Shafi'i, Maliki, Hanbali)",
            Madhab.HANAFI to "Hanafi (Double Shadow Length)"
          )

          madhabs.forEach { (m, label) ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.setMadhab(m) }
                .testTag("madhab_${m.name.lowercase()}")
                .padding(vertical = DesignTokens.Spacing.Tiny),
              verticalAlignment = Alignment.CenterVertically
            ) {
              RadioButton(
                selected = madhab == m,
                onClick = { viewModel.setMadhab(m) },
                colors = RadioButtonDefaults.colors(selectedColor = DesignTokens.Colors.PrimaryGold)
              )
              Text(
                text = label,
                style = DesignTokens.Typography.Body,
                color = if (madhab == m) DesignTokens.Colors.PrimaryText else DesignTokens.Colors.SecondaryText
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(DesignTokens.Spacing.Medium))

      // Section: System Preferences
      SettingsSectionHeader("SYSTEM PREFERENCES")
      SettingsCard {
        // Time format Selector
        SettingsRow(
          title = stringResource(R.string.time_format),
          subtitle = "Display prayer times in 24h format",
          icon = Icons.Outlined.AccessTime
        ) {
          Switch(
            checked = is24Hour,
            onCheckedChange = { viewModel.setIs24Hour(it) },
            modifier = Modifier.testTag("time_format_switch"),
            colors = SwitchDefaults.colors(
              checkedThumbColor = DesignTokens.Colors.PrimaryGold,
              checkedTrackColor = DesignTokens.Colors.SecondaryGold.copy(alpha = 0.5f),
              uncheckedThumbColor = DesignTokens.Colors.SecondaryText,
              uncheckedTrackColor = DesignTokens.Colors.Divider
            )
          )
        }

        Divider(color = DesignTokens.Colors.Divider, thickness = 1.dp)

        // Notification Preferences
        SettingsRow(
          title = stringResource(R.string.enable_notifications),
          subtitle = "Reminders at the entrance of each prayer time",
          icon = Icons.Outlined.Notifications
        ) {
          Switch(
            checked = notificationsEnabled,
            onCheckedChange = { viewModel.setNotificationsEnabled(it) },
            modifier = Modifier.testTag("notifications_switch"),
            colors = SwitchDefaults.colors(
              checkedThumbColor = DesignTokens.Colors.PrimaryGold,
              checkedTrackColor = DesignTokens.Colors.SecondaryGold.copy(alpha = 0.5f),
              uncheckedThumbColor = DesignTokens.Colors.SecondaryText,
              uncheckedTrackColor = DesignTokens.Colors.Divider
            )
          )
        }

        Divider(color = DesignTokens.Colors.Divider, thickness = 1.dp)

        // Language / اللغة selector
        Column(modifier = Modifier.padding(DesignTokens.Spacing.Medium)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Translate,
              contentDescription = null,
              tint = DesignTokens.Colors.PrimaryGold,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.Medium))
            Text(
              stringResource(R.string.language),
              style = DesignTokens.Typography.Body.copy(fontWeight = FontWeight.Medium),
              color = DesignTokens.Colors.PrimaryText
            )
          }
          Spacer(modifier = Modifier.height(DesignTokens.Spacing.Small))

          val languages = listOf(
            "device" to stringResource(R.string.device_default),
            "en" to stringResource(R.string.english),
            "ar" to stringResource(R.string.arabic)
          )

          languages.forEach { (lang, label) ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.setLanguage(lang) }
                .testTag("lang_${lang}")
                .padding(vertical = DesignTokens.Spacing.Tiny),
              verticalAlignment = Alignment.CenterVertically
            ) {
              RadioButton(
                selected = languageState == lang,
                onClick = { viewModel.setLanguage(lang) },
                colors = RadioButtonDefaults.colors(selectedColor = DesignTokens.Colors.PrimaryGold)
              )
              Text(
                text = label,
                style = DesignTokens.Typography.Body,
                color = if (languageState == lang) DesignTokens.Colors.PrimaryText else DesignTokens.Colors.SecondaryText
              )
            }
          }
        }
      }

      if (notificationsEnabled) {
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Medium))
        SettingsSectionHeader(stringResource(R.string.prayer_notifications_header))
        SettingsCard {
          val prayerToggles = listOf(
            Triple(R.string.fajr_notification, Icons.Outlined.Bedtime, fajrNotifEnabled) to { enabled: Boolean -> viewModel.setFajrNotifEnabled(enabled) },
            Triple(R.string.dhuhr_notification, Icons.Outlined.WbSunny, dhuhrNotifEnabled) to { enabled: Boolean -> viewModel.setDhuhrNotifEnabled(enabled) },
            Triple(R.string.asr_notification, Icons.Outlined.WbSunny, asrNotifEnabled) to { enabled: Boolean -> viewModel.setAsrNotifEnabled(enabled) },
            Triple(R.string.maghrib_notification, Icons.Outlined.WbSunny, maghribNotifEnabled) to { enabled: Boolean -> viewModel.setMaghribNotifEnabled(enabled) },
            Triple(R.string.isha_notification, Icons.Outlined.Bedtime, ishaNotifEnabled) to { enabled: Boolean -> viewModel.setIshaNotifEnabled(enabled) }
          )

          prayerToggles.forEachIndexed { idx, (item, onCheckedChange) ->
            val (titleRes, icon, isChecked) = item
            val prayerKey = when (idx) {
              0 -> "fajr"
              1 -> "dhuhr"
              2 -> "asr"
              3 -> "maghrib"
              else -> "isha"
            }
            SettingsRow(
              title = stringResource(titleRes),
              subtitle = stringResource(R.string.prayer_notifications_subtitle),
              icon = icon
            ) {
              Switch(
                checked = isChecked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag("${prayerKey}_notif_switch"),
                colors = SwitchDefaults.colors(
                  checkedThumbColor = DesignTokens.Colors.PrimaryGold,
                  checkedTrackColor = DesignTokens.Colors.SecondaryGold.copy(alpha = 0.5f),
                  uncheckedThumbColor = DesignTokens.Colors.SecondaryText,
                  uncheckedTrackColor = DesignTokens.Colors.Divider
                )
              )
            }
            if (idx < prayerToggles.lastIndex) {
              HorizontalDivider(color = DesignTokens.Colors.Divider, thickness = 1.dp)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(32.dp))
    }

    if (showCityPicker) {
      CityPickerDialog(
        onDismissRequest = { showCityPicker = false },
        onCitySelected = { city ->
          viewModel.setManualLocation(city.displayName, city.latitude, city.longitude)
        }
      )
    }
  }
}

@Composable
fun SettingsSectionHeader(title: String) {
  Text(
    text = title,
    style = DesignTokens.Typography.Caption.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
    color = DesignTokens.Colors.SecondaryGold,
    modifier = Modifier.padding(start = 4.dp, bottom = DesignTokens.Spacing.Small)
  )
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(DesignTokens.Radius.Medium),
    colors = CardDefaults.cardColors(containerColor = DesignTokens.Colors.CardBackground),
    border = DesignTokens.CardStroke,
    content = content
  )
}

@Composable
fun SettingsRow(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  action: @Composable () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(DesignTokens.Spacing.Medium),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = DesignTokens.Colors.PrimaryGold,
      modifier = Modifier.size(24.dp)
    )
    Spacer(modifier = Modifier.width(DesignTokens.Spacing.Medium))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        title,
        style = DesignTokens.Typography.Body.copy(fontWeight = FontWeight.Medium),
        color = DesignTokens.Colors.PrimaryText
      )
      Text(
        subtitle,
        style = DesignTokens.Typography.Caption,
        color = DesignTokens.Colors.SecondaryText
      )
    }
    action()
  }
}
