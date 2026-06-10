package com.zen.alarmobatbang.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.data.entity.DoseLogEntity
import com.zen.alarmobatbang.data.entity.MedicineEntity
import com.zen.alarmobatbang.data.entity.MedicineType
import com.zen.alarmobatbang.data.repository.CellStatus
import com.zen.alarmobatbang.scheduler.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MedicineSlot(
    val medicineId: Long,
    val name: String,
    val type: MedicineType,
    val dose: String,
    val scheduledHour: Int,
    val scheduledMinute: Int,
    val status: CellStatus
)

data class TimeSlot(
    val hour: Int,
    val minute: Int,
    val medicines: List<MedicineSlot>,
    val isCurrent: Boolean
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as App
    private val repository = app.repository

    val timeSlots = MutableLiveData<List<TimeSlot>>(emptyList())
    val isLoading = MutableLiveData(false)
    val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)

    private var lastMedicines: List<MedicineEntity> = emptyList()
    private var lastLogs: List<DoseLogEntity> = emptyList()

    init {
        refresh()
    }

    fun refresh() {
        isLoading.postValue(true)
        CoroutineScope(Dispatchers.IO).launch {
            val medicines = repository.getAllActiveMedicines()
            val today = repository.getTodayDate()
            val doseLogs = repository.getDoseLogsForDate(today)

            lastMedicines = medicines
            lastLogs = doseLogs

            val slots = buildTimeSlots(medicines, doseLogs)

            withContext(Dispatchers.Main) {
                timeSlots.value = slots
                isLoading.value = false
            }

            AlarmScheduler.scheduleAlarmsForMedicines(app, medicines, today)
        }
    }

    fun confirmDose(medicineId: Long, hour: Int, minute: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            val today = repository.getTodayDate()
            repository.confirmDose(
                medicineId = medicineId,
                date = today,
                scheduledHour = hour,
                scheduledMinute = minute
            )
            refresh()
        }
    }

    private fun buildTimeSlots(
        medicines: List<MedicineEntity>,
        doseLogs: List<DoseLogEntity>
    ): List<TimeSlot> {
        val hourMap = linkedMapOf<Int, MutableList<Pair<MedicineEntity, Int>>>()

        for (medicine in medicines) {
            if (!medicine.isActive) continue
            val schedules = medicine.calculateSchedules()
            for (schedule in schedules) {
                hourMap.getOrPut(schedule.hour) { mutableListOf() }
                    .add(medicine to schedule.minute)
            }
        }

        val sortedHours = hourMap.keys.sorted()
        val result = mutableListOf<TimeSlot>()

        for (hour in sortedHours) {
            val medsAtHour = hourMap[hour] ?: continue
            val sortedMeds = medsAtHour.sortedWith(
                compareBy<Pair<MedicineEntity, Int>> { it.first.type == MedicineType.SALEP }
                    .thenBy { it.first.name }
            )

            val medicineSlots = sortedMeds.mapIndexed { index, (medicine, _) ->
                val minute = index * 5
                val log = doseLogs.find {
                    it.medicineId == medicine.id &&
                            it.scheduledHour == hour &&
                            it.scheduledMinute == minute
                }

                val status = determineStatus(hour, minute, log)

                MedicineSlot(
                    medicineId = medicine.id,
                    name = medicine.name,
                    type = medicine.type,
                    dose = medicine.doseDescription,
                    scheduledHour = hour,
                    scheduledMinute = minute,
                    status = status
                )
            }

            val now = java.util.Calendar.getInstance()
            val nowHour = now.get(java.util.Calendar.HOUR_OF_DAY)
            val nowMinute = now.get(java.util.Calendar.MINUTE)
            val isCurrent = hour == nowHour

            result.add(TimeSlot(hour, 0, medicineSlots, isCurrent))
        }

        return result
    }

    private fun determineStatus(
        scheduledHour: Int,
        scheduledMinute: Int,
        log: DoseLogEntity?
    ): CellStatus {
        if (log?.confirmedAt != null) {
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, scheduledHour)
                set(java.util.Calendar.MINUTE, scheduledMinute)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val diff = (log.confirmedAt - cal.timeInMillis) / 60000
            return if (diff > 30) CellStatus.LATE else CellStatus.CONFIRMED
        }

        val now = java.util.Calendar.getInstance()
        val schedCal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, scheduledHour)
            set(java.util.Calendar.MINUTE, scheduledMinute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }

        return if (now.timeInMillis > schedCal.timeInMillis + 30 * 60 * 1000) {
            CellStatus.MISSED
        } else {
            CellStatus.SCHEDULED
        }
    }
}
