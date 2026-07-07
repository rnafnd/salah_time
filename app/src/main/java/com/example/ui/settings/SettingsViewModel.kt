package com.example.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import com.example.data.SettingsDataStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(context: Context) : ViewModel() {

  val settings = SettingsDataStore(context)

  val calculationMethod: StateFlow<CalculationMethod> = settings.calculationMethodFlow.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), CalculationMethod.UMM_AL_QURA
  )

  val madhab: StateFlow<Madhab> = settings.madhabFlow.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), Madhab.SHAFI
  )

  val is24Hour: StateFlow<Boolean> = settings.is24HourFlow.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), false
  )

  val locationSource: StateFlow<String> = settings.locationSourceFlow.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), "manual"
  )

  val cityName: StateFlow<String> = settings.cityNameFlow.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), "Jeddah, Saudi Arabia"
  )

  val notificationsEnabled: StateFlow<Boolean> = settings.notificationsEnabledFlow.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), true
  )

  val language: StateFlow<String> = settings.languageFlow.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), "device"
  )

  fun setCalculationMethod(method: CalculationMethod) {
    viewModelScope.launch { settings.setCalculationMethod(method) }
  }

  fun setMadhab(madhab: Madhab) {
    viewModelScope.launch { settings.setMadhab(madhab) }
  }

  fun setIs24Hour(is24Hour: Boolean) {
    viewModelScope.launch { settings.setIs24Hour(is24Hour) }
  }

  fun setLocationSource(source: String) {
    viewModelScope.launch { settings.setLocationSource(source) }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { settings.setNotificationsEnabled(enabled) }
  }

  fun setLanguage(language: String) {
    viewModelScope.launch { settings.setLanguage(language) }
  }

  fun setManualLocation(city: String, lat: Double, lon: Double) {
    viewModelScope.launch { settings.setManualLocation(city, lat, lon) }
  }
}
