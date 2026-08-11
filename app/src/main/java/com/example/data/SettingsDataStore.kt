package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "salah_time_settings")

class SettingsDataStore(private val context: Context) {

  companion object {
    val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
    val MADHAB = stringPreferencesKey("madhab")
    val IS_24_HOUR = booleanPreferencesKey("is_24_hour")
    val LOCATION_SOURCE = stringPreferencesKey("location_source") // "auto" or "manual"
    val MANUAL_CITY_NAME = stringPreferencesKey("manual_city_name")
    val MANUAL_LATITUDE = doublePreferencesKey("manual_latitude")
    val MANUAL_LONGITUDE = doublePreferencesKey("manual_longitude")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val LANGUAGE = stringPreferencesKey("language") // "device", "en", "ar"
    
    val FAJR_NOTIF_ENABLED = booleanPreferencesKey("fajr_notif_enabled")
    val DHUHR_NOTIF_ENABLED = booleanPreferencesKey("dhuhr_notif_enabled")
    val ASR_NOTIF_ENABLED = booleanPreferencesKey("asr_notif_enabled")
    val MAGHRIB_NOTIF_ENABLED = booleanPreferencesKey("maghrib_notif_enabled")
    val ISHA_NOTIF_ENABLED = booleanPreferencesKey("isha_notif_enabled")
  }

  val calculationMethodFlow: Flow<CalculationMethod> = context.dataStore.data.map { prefs ->
    val name = prefs[CALCULATION_METHOD] ?: CalculationMethod.UMM_AL_QURA.name
    try { CalculationMethod.valueOf(name) } catch (e: Exception) { CalculationMethod.UMM_AL_QURA }
  }

  val madhabFlow: Flow<Madhab> = context.dataStore.data.map { prefs ->
    val name = prefs[MADHAB] ?: Madhab.SHAFI.name
    try { Madhab.valueOf(name) } catch (e: Exception) { Madhab.SHAFI }
  }

  val is24HourFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[IS_24_HOUR] ?: false
  }

  val locationSourceFlow: Flow<String> = context.dataStore.data.map { prefs ->
    prefs[LOCATION_SOURCE] ?: "manual" // Default to manual first, to support offline or instant load
  }

  val cityNameFlow: Flow<String> = context.dataStore.data.map { prefs ->
    prefs[MANUAL_CITY_NAME] ?: "Jeddah, Saudi Arabia"
  }

  val latitudeFlow: Flow<Double> = context.dataStore.data.map { prefs ->
    prefs[MANUAL_LATITUDE] ?: 21.4858
  }

  val longitudeFlow: Flow<Double> = context.dataStore.data.map { prefs ->
    prefs[MANUAL_LONGITUDE] ?: 39.1879
  }

  val notificationsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[NOTIFICATIONS_ENABLED] ?: true
  }

  val languageFlow: Flow<String> = context.dataStore.data.map { prefs ->
    prefs[LANGUAGE] ?: "device"
  }

  val fajrNotifEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[FAJR_NOTIF_ENABLED] ?: true
  }

  val dhuhrNotifEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[DHUHR_NOTIF_ENABLED] ?: true
  }

  val asrNotifEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[ASR_NOTIF_ENABLED] ?: true
  }

  val maghribNotifEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[MAGHRIB_NOTIF_ENABLED] ?: true
  }

  val ishaNotifEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[ISHA_NOTIF_ENABLED] ?: true
  }

  suspend fun isPrayerNotificationEnabled(prayerName: String): Boolean {
    val key = when (prayerName.uppercase()) {
      "FAJR" -> FAJR_NOTIF_ENABLED
      "DHUHR" -> DHUHR_NOTIF_ENABLED
      "ASR" -> ASR_NOTIF_ENABLED
      "MAGHRIB" -> MAGHRIB_NOTIF_ENABLED
      "ISHA" -> ISHA_NOTIF_ENABLED
      else -> return true
    }
    val prefs = context.dataStore.data.first()
    return prefs[key] ?: true
  }

  // Setters
  suspend fun setLanguage(language: String) {
    context.dataStore.edit { prefs -> prefs[LANGUAGE] = language }
  }

  suspend fun setCalculationMethod(method: CalculationMethod) {
    context.dataStore.edit { prefs -> prefs[CALCULATION_METHOD] = method.name }
  }

  suspend fun setMadhab(madhab: Madhab) {
    context.dataStore.edit { prefs -> prefs[MADHAB] = madhab.name }
  }

  suspend fun setIs24Hour(is24Hour: Boolean) {
    context.dataStore.edit { prefs -> prefs[IS_24_HOUR] = is24Hour }
  }

  suspend fun setLocationSource(source: String) {
    context.dataStore.edit { prefs -> prefs[LOCATION_SOURCE] = source }
  }

  suspend fun setManualLocation(city: String, lat: Double, lon: Double) {
    context.dataStore.edit { prefs ->
      prefs[MANUAL_CITY_NAME] = city
      prefs[MANUAL_LATITUDE] = lat
      prefs[MANUAL_LONGITUDE] = lon
    }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setFajrNotifEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[FAJR_NOTIF_ENABLED] = enabled }
  }

  suspend fun setDhuhrNotifEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[DHUHR_NOTIF_ENABLED] = enabled }
  }

  suspend fun setAsrNotifEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[ASR_NOTIF_ENABLED] = enabled }
  }

  suspend fun setMaghribNotifEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[MAGHRIB_NOTIF_ENABLED] = enabled }
  }

  suspend fun setIshaNotifEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[ISHA_NOTIF_ENABLED] = enabled }
  }
}
