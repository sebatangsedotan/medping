package com.zen.alarmobatbang.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zen.alarmobatbang.MainActivity
import com.zen.alarmobatbang.R
import com.zen.alarmobatbang.receiver.AlarmReceiver

object AlarmNotificationHelper {

    const val CHANNEL_ID = "alarm_obat_mata"
    const val NOTIFICATION_ID_BASE = 1000
    const val ACTION_CONFIRM = "com.zen.alarmobatbang.action.CONFIRM"
    const val ACTION_SNOOZE = "com.zen.alarmobatbang.action.SNOOZE"
    const val EXTRA_MEDICINE_ID = "medicine_id"
    const val EXTRA_MEDICINE_NAME = "medicine_name"
    const val EXTRA_SCHEDULED_HOUR = "scheduled_hour"
    const val EXTRA_SCHEDULED_MINUTE = "scheduled_minute"
    const val EXTRA_DOSE = "dose"
    const val EXTRA_DATE = "date"

    fun createChannel(context: Context) {
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alarm untuk jadwal konsumsi obat mata"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 300, 500, 300, 500)
            setSound(alarmSound, audioAttributes)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setBypassDnd(true)
            }
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun showNotification(
        context: Context,
        medicineId: Long,
        medicineName: String,
        scheduledHour: Int,
        scheduledMinute: Int,
        dose: String,
        date: String
    ) {
        val notificationId = NOTIFICATION_ID_BASE + medicineId.toInt() * 100 + scheduledHour * 2 + scheduledMinute / 5

        val timeStr = String.format("%02d:%02d", scheduledHour, scheduledMinute)

        val confirmIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_CONFIRM
            putExtra(EXTRA_MEDICINE_ID, medicineId)
            putExtra(EXTRA_MEDICINE_NAME, medicineName)
            putExtra(EXTRA_SCHEDULED_HOUR, scheduledHour)
            putExtra(EXTRA_SCHEDULED_MINUTE, scheduledMinute)
            putExtra(EXTRA_DATE, date)
            putExtra(EXTRA_DOSE, dose)
        }
        val confirmPending = PendingIntent.getBroadcast(
            context,
            notificationId,
            confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_MEDICINE_ID, medicineId)
            putExtra(EXTRA_MEDICINE_NAME, medicineName)
            putExtra(EXTRA_SCHEDULED_HOUR, scheduledHour)
            putExtra(EXTRA_SCHEDULED_MINUTE, scheduledMinute)
            putExtra(EXTRA_DATE, date)
            putExtra(EXTRA_DOSE, dose)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notificationId + 1,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            0,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(medicineName)
            .setContentText("$dose · $timeStr — Waktunya minum obat!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setSound(alarmSound, android.media.AudioManager.STREAM_ALARM)
            .setVibrate(longArrayOf(0, 500, 300, 500, 300, 500))
            .setContentIntent(contentPending)
            .addAction(0, context.getString(R.string.already_taken), confirmPending)
            .addAction(0, context.getString(R.string.snooze), snoozePending)
            .setTimeoutAfter(30 * 60 * 1000L)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED
            ) {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        } else {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun cancelNotification(context: Context, medicineId: Long, scheduledHour: Int, scheduledMinute: Int) {
        val notificationId = NOTIFICATION_ID_BASE + medicineId.toInt() * 100 + scheduledHour * 2 + scheduledMinute / 5
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
