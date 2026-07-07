package com.example.location

data class CityInfo(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val country: String
) {
  val displayName: String get() = "$name, $country"
}

object CitySelector {
  val majorCities = listOf(
    CityInfo("Mecca", 21.3891, 39.8579, "Saudi Arabia"),
    CityInfo("Medina", 24.4672, 39.6111, "Saudi Arabia"),
    CityInfo("Jeddah", 21.4858, 39.1879, "Saudi Arabia"),
    CityInfo("Riyadh", 24.7136, 46.6753, "Saudi Arabia"),
    CityInfo("Cairo", 30.0444, 31.2357, "Egypt"),
    CityInfo("Istanbul", 41.0082, 28.9784, "Turkey"),
    CityInfo("London", 51.5074, -0.1278, "United Kingdom"),
    CityInfo("New York", 40.7128, -74.0060, "United States"),
    CityInfo("Jakarta", -6.2088, 106.8456, "Indonesia"),
    CityInfo("Kuala Lumpur", 3.1390, 101.6869, "Malaysia"),
    CityInfo("Karachi", 24.8607, 67.0011, "Pakistan"),
    CityInfo("Dubai", 25.2048, 55.2708, "United Arab Emirates"),
    CityInfo("Baghdad", 33.3152, 44.3661, "Iraq"),
    CityInfo("Amman", 31.9522, 35.9101, "Jordan"),
    CityInfo("Casablanca", 33.5731, -7.5898, "Morocco"),
    CityInfo("Toronto", 43.6532, -79.3832, "Canada"),
    CityInfo("Sydney", -33.8688, 151.2093, "Australia")
  )
}
