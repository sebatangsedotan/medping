package com.zen.alarmobatbang.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.zen.alarmobatbang.data.entity.MedicineEntity
import com.zen.alarmobatbang.data.entity.MedicineType
import com.zen.alarmobatbang.data.repository.MedicineRepository
import com.zen.alarmobatbang.receiver.AlarmReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object AlarmScheduler {

    fun scheduleDailyAlarms(context: Context, repository: MedicineRepository) {
        CoroutineScope(Dispatchers.IO).launch {
            val medicines = repository.getAllActiveMedicines()
            val today = repository.getTodayDate()
            scheduleAlarmsForMedicines(context, medicines, today)
        }
    }

    fun scheduleAlarmsForMedicines(
        context: Context,
        medicines: List<MedicineEntity>,
        date: String
    ) {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean("alarms_disabled", false)) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val hourMap = mutableMapOf<Int, MutableList<MedicineEntity>>()

        for (medicine in medicines) {
            if (!medicine.isActive) continue
            val schedules = medicine.calculateSchedules()

            for (schedule in schedules) {
                hourMap.getOrPut(schedule.hour) { mutableListOf() }.add(medicine)
            }
        }

        for ((hour, medsAtHour) in hourMap) {
            val sorted = medsAtHour.sortedWith(
                compareBy<MedicineEntity> { it.type == MedicineType.SALEP }
                    .thenBy { it.name }
            )

            sorted.forEachIndexed { index, medicine ->
                val minute = index * 5
                val calendar = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                if (calendar.timeInMillis <= System.currentTimeMillis()) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                }

                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    action = "com.zen.alarmobatbang.ALARM_TRIGGER"
                    putExtra(AlarmReceiver.EXTRA_MEDICINE_ID, medicine.id)
                    putExtra(AlarmReceiver.EXTRA_MEDICINE_NAME, medicine.name)
                    putExtra(AlarmReceiver.EXTRA_SCHEDULED_HOUR, hour)
                    putExtra(AlarmReceiver.EXTRA_SCHEDULED_MINUTE, minute)
                    putExtra(AlarmReceiver.EXTRA_DOSE, medicine.doseDescription)
                    putExtra(AlarmReceiver.EXTRA_DATE, date)
                }

                val requestCode = (medicine.id.toInt() * 10000 + hour * 100 + minute)
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (alarmManager.canScheduleExactAlarms()) {
                            alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                calendar.timeInMillis,
                                pendingIntent
                            )
                        }
                    } else {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.timeInMillis,
                            pendingIntent
                        )
                    }
                } catch (e: SecurityException) {
                    e.printStackTrace()
                }
            }
        }
    }
}
