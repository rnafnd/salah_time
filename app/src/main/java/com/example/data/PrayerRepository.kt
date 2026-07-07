package com.example.data

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import kotlinx.datetime.LocalDate

class PrayerRepository {
  fun getPrayerTimes(
    latitude: Double,
    longitude: Double,
    date: LocalDate,
    method: CalculationMethod,
    madhab: Madhab
  ): PrayerTimes {
    val coordinates = Coordinates(latitude, longitude)
    val dateComponents = DateComponents(date.year, date.monthNumber, date.dayOfMonth)
    val params = method.parameters
    params.madhab = madhab
    return PrayerTimes(coordinates, dateComponents, params)
  }
}
