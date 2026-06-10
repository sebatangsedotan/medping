package com.zen.alarmobatbang.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.data.entity.DoseLogEntity
import com.zen.alarmobatbang.data.entity.MedicineEntity
import com.zen.alarmobatbang.data.entity.MedicineType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class HistoryItem(
    val medicineId: Long,
    val medicineName: String,
    val medicineType: MedicineType,
    val date: String,
    val scheduledHour: Int,
    val scheduledMinute: Int,
    val confirmedAt: Long?,
    val status: String
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as App
    private val repository = app.repository

    val historyItems = MutableLiveData<List<HistoryItem>>(emptyList())
    val compliancePercent = MutableLiveData<Int>(0)

    fun loadHistory() {
        CoroutineScope(Dispatchers.IO).launch {
            val today = LocalDate.now()
            val sevenDaysAgo = today.minusDays(7)
            val formatter = DateTimeFormatter.ISO_LOCAL_DATE

            val logs = repository.getDoseLogsByDateRange(
                sevenDaysAgo.format(formatter),
                today.format(formatter)
            )

            val medicines = repository.getAllMedicines().associateBy { it.id }

            val items = logs.mapNotNull { log ->
                val med = medicines[log.medicineId] ?: return@mapNotNull null
                val status = when {
                    log.confirmedAt != null -> {
                        val schedTime = computeScheduleTime(log.scheduledHour, log.scheduledMinute)
                        val diff = (log.confirmedAt - schedTime) / 60000
                        if (diff > 30) "Terlambat" else "Tepat Waktu"
                    }
                    else -> "Terlewat"
                }

                HistoryItem(
                    medicineId = log.medicineId,
                    medicineName = med.name,
                    medicineType = med.type,
                    date = log.date,
                    scheduledHour = log.scheduledHour,
                    scheduledMinute = log.scheduledMinute,
                    confirmedAt = log.confirmedAt,
                    status = status
                )
            }.sortedByDescending { "${it.date}-${String.format("%02d:%02d", it.scheduledHour, it.scheduledMinute)}" }

            val confirmedCount = items.count { it.confirmedAt != null }
            val totalScheduled = items.size
            val percent = if (totalScheduled > 0) (confirmedCount * 100 / totalScheduled) else 0

            withContext(Dispatchers.Main) {
                historyItems.value = items
                compliancePercent.value = percent
            }
        }
    }

    private fun computeScheduleTime(hour: Int, minute: Int): Long {
        return java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
