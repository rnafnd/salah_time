package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerRecordDao {
    @Query("SELECT * FROM prayer_records WHERE date = :date")
    fun getRecordsForDate(date: String): Flow<List<PrayerRecord>>

    @Query("SELECT * FROM prayer_records")
    fun getAllRecordsFlow(): Flow<List<PrayerRecord>>

    @Query("SELECT SUM(hasanatEarned) FROM prayer_records")
    fun getTotalHasanatFlow(): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateRecord(record: PrayerRecord)

    @Query("DELETE FROM prayer_records WHERE id = :id")
    suspend fun deleteRecordById(id: String)
}
