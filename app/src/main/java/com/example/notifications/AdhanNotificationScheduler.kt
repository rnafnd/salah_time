package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.PrayerRepository
import com.example.data.SettingsDataStore
import com.example.domain.PrayerPeriod
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

object AdhanNotificationScheduler {

  suspend fun scheduleAlarms(context: Context) {
    val settings = SettingsDataStore(context)
    val enabled = settings.notificationsEnabledFlow.first()
    if (!enabled) {
      cancelAllAlarms(context)
      return
    }

    val lat = settings.latitudeFlow.first()
    val lon = settings.longitudeFlow.first()
    val method = settings.calculationMethodFlow.first()
    val madhab = settings.madhabFlow.first()

    val now = Clock.System.now()
    val timeZone = TimeZone.currentSystemDefault()
    val today = now.toLocalDateTime(timeZone).date
    val tomorrow = LocalDate.fromEpochDays(today.toEpochDays() + 1)

    val prayerRepo = PrayerRepository()
    val todayTimes = prayerRepo.getPrayerTimes(lat, lon, today, method, madhab)
    val tomorrowTimes = prayerRepo.getPrayerTimes(lat, lon, tomorrow, method, madhab)

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    val scheduleQueue = listOf(
      AlarmData("Fajr", todayTimes.fajr.time),
      AlarmData("Dhuhr", todayTimes.dhuhr.time),
      AlarmData("Asr", todayTimes.asr.time),
      AlarmData("Maghrib", todayTimes.maghrib.time),
      AlarmData("Isha", todayTimes.isha.time),
      AlarmData("Fajr", tomorrowTimes.fajr.time),
      AlarmData("Dhuhr", tomorrowTimes.dhuhr.time)
    )

    val nowMs = now.toEpochMilliseconds()

    scheduleQueue.forEachIndexed { index, alarm ->
      val prayerEnabled = settings.isPrayerNotificationEnabled(alarm.name)
      
      val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
        putExtra("PRAYER_NAME", alarm.name)
      }

      val pendingIntent = PendingIntent.getBroadcast(
        context,
        index,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      if (alarm.timeMs > nowMs && prayerEnabled) {
        try {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
              alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                alarm.timeMs,
                pendingIntent
              )
            } else {
              alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                alarm.timeMs,
                pendingIntent
              )
            }
          } else {
            alarmManager.setExactAndAllowWhileIdle(
              AlarmManager.RTC_WAKEUP,
              alarm.timeMs,
              pendingIntent
            )
          }
        } catch (e: Exception) {
          // Fallback to inexact set
          try {
            alarmManager.set(
              AlarmManager.RTC_WAKEUP,
              alarm.timeMs,
              pendingIntent
            )
          } catch (ex: Exception) {
            // Ignore
          }
        }
      } else {
        try {
          alarmManager.cancel(pendingIntent)
          pendingIntent.cancel()
        } catch (e: Exception) {
          // Ignore
        }
      }
    }
  }

  fun cancelAllAlarms(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    for (index in 0..10) {
      val intent = Intent(context, AdhanAlarmReceiver::class.java)
      val pendingIntent = PendingIntent.getBroadcast(
        context,
        index,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
      )
      if (pendingIntent != null) {
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
      }
    }
  }

  private data class AlarmData(val name: String, val timeMs: Long)
}
