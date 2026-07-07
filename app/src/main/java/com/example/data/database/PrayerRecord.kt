package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_records")
data class PrayerRecord(
    @PrimaryKey val id: String, // Format: YYYY-MM-DD_PRAYERNAME
    val date: String,           // YYYY-MM-DD
    val prayerName: String,     // FAJR, DHUHR, etc.
    val status: String,         // PENDING, DONE_ON_TIME, DONE_LATE, MISSED
    val loggedAtMs: Long,
    val hasanatEarned: Int
)
