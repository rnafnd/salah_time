package com.example.ui.home

import com.example.domain.PrayerDay

sealed interface HomeUiState {
  object Loading : HomeUiState
  data class Success(val prayerDay: PrayerDay) : HomeUiState
  object PermissionRequired : HomeUiState
  object LocationUnavailable : HomeUiState
  data class CalculationError(val message: String) : HomeUiState
}
