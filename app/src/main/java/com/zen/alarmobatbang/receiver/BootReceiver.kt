package com.zen.alarmobatbang.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.scheduler.AlarmScheduler

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val app = context.applicationContext as App
            AlarmScheduler.scheduleDailyAlarms(context, app.repository)
        }
    }
}
