package com.zen.alarmobatbang.receiver

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.notification.AlarmNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_MEDICINE_ID = "medicine_id"
        const val EXTRA_MEDICINE_NAME = "medicine_name"
        const val EXTRA_SCHEDULED_HOUR = "scheduled_hour"
        const val EXTRA_SCHEDULED_MINUTE = "scheduled_minute"
        const val EXTRA_DOSE = "dose"
        const val EXTRA_DATE = "date"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as App

        when (intent.action) {
            "com.zen.alarmobatbang.ALARM_TRIGGER" -> {
                handleAlarmTrigger(context, intent, app)
            }
            AlarmNotificationHelper.ACTION_CONFIRM -> {
                handleConfirm(context, intent, app)
            }
            AlarmNotificationHelper.ACTION_SNOOZE -> {
                handleSnooze(context, intent, app)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleAlarmTrigger(context: Context, intent: Intent, app: App) {
        val medicineId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1)
        val medicineName = intent.getStringExtra(EXTRA_MEDICINE_NAME) ?: return
        val scheduledHour = intent.getIntExtra(EXTRA_SCHEDULED_HOUR, -1)
        val scheduledMinute = intent.getIntExtra(EXTRA_SCHEDULED_MINUTE, -1)
        val dose = intent.getStringExtra(EXTRA_DOSE) ?: ""
        val date = intent.getStringExtra(EXTRA_DATE) ?: app.repository.getTodayDate()

        if (medicineId < 0) return

        AlarmNotificationHelper.showNotification(
            context = context,
            medicineId = medicineId,
            medicineName = medicineName,
            scheduledHour = scheduledHour,
            scheduledMinute = scheduledMinute,
            dose = dose,
            date = date
        )
    }

    private fun handleConfirm(context: Context, intent: Intent, app: App) {
        val medicineId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1)
        val scheduledHour = intent.getIntExtra(EXTRA_SCHEDULED_HOUR, -1)
        val scheduledMinute = intent.getIntExtra(EXTRA_SCHEDULED_MINUTE, -1)
        val date = intent.getStringExtra(EXTRA_DATE) ?: return

        if (medicineId < 0) return

        CoroutineScope(Dispatchers.IO).launch {
            app.repository.confirmDose(
                medicineId = medicineId,
                date = date,
                scheduledHour = scheduledHour,
                scheduledMinute = scheduledMinute
            )
        }

        AlarmNotificationHelper.cancelNotification(context, medicineId, scheduledHour, scheduledMinute)
    }

    @SuppressLint("MissingPermission")
    private fun handleSnooze(context: Context, intent: Intent, app: App) {
        val medicineId = intent.getLongExtra(EXTRA_MEDICINE_ID, -1)
        val medicineName = intent.getStringExtra(EXTRA_MEDICINE_NAME) ?: return
        val scheduledHour = intent.getIntExtra(EXTRA_SCHEDULED_HOUR, -1)
        val scheduledMinute = intent.getIntExtra(EXTRA_SCHEDULED_MINUTE, -1)
        val dose = intent.getStringExtra(EXTRA_DOSE) ?: ""
        val date = intent.getStringExtra(EXTRA_DATE) ?: app.repository.getTodayDate()

        if (medicineId < 0) return

        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val snoozeMinutes = prefs.getInt("snooze_minutes", 10)

        AlarmNotificationHelper.cancelNotification(context, medicineId, scheduledHour, scheduledMinute)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val snoozeTime = Calendar.getInstance().apply {
            add(Calendar.MINUTE, snoozeMinutes)
        }

        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.zen.alarmobatbang.ALARM_TRIGGER"
            putExtra(EXTRA_MEDICINE_ID, medicineId)
            putExtra(EXTRA_MEDICINE_NAME, medicineName)
            putExtra(EXTRA_SCHEDULED_HOUR, scheduledHour)
            putExtra(EXTRA_SCHEDULED_MINUTE, scheduledMinute)
            putExtra(EXTRA_DOSE, dose)
            putExtra(EXTRA_DATE, date)
        }

        val requestCode = medicineId.toInt() * 10000 + scheduledHour * 100 + scheduledMinute + 5000
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                snoozeTime.timeInMillis,
                pendingIntent
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }
}
