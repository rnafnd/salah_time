package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AdhanAlarmReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val prayerName = intent.getStringExtra("PRAYER_NAME") ?: "Salah"

    // Check if notification is enabled in Settings
    val settings = SettingsDataStore(context)
    val scope = CoroutineScope(Dispatchers.IO)

    scope.launch {
      val enabled = settings.notificationsEnabledFlow.first()
      val prayerEnabled = settings.isPrayerNotificationEnabled(prayerName)
      if (enabled && prayerEnabled) {
        showNotification(context, prayerName)
      }
      
      // Reschedule next batch of alarms
      AdhanNotificationScheduler.scheduleAlarms(context)
    }
  }

  private fun showNotification(context: Context, prayerName: String) {
    val channelId = "salah_time_alerts"
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        channelId,
        "Salah Time Alerts",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Adhan notification alerts at prayer times"
      }
      manager.createNotificationChannel(channel)
    }

    val intent = Intent(context, MainActivity::class.java)
    val pendingIntent = PendingIntent.getActivity(
      context,
      0,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Using a standard, high-quality outline icon (like notifications or launcher ic)
    val notification = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
      .setContentTitle("Salah Time")
      .setContentText("It is time for $prayerName prayer.")
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .build()

    manager.notify(prayerName.hashCode(), notification)
  }
}
