package com.zen.alarmobatbang.data.repository

import com.zen.alarmobatbang.data.db.DoseLogDao
import com.zen.alarmobatbang.data.db.MedicineDao
import com.zen.alarmobatbang.data.entity.DoseLogEntity
import com.zen.alarmobatbang.data.entity.MedicineEntity
import com.zen.alarmobatbang.data.entity.MedicineType
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class ScheduledTime(
    val hour: Int,
    val minute: Int
)

data class ScheduleItem(
    val medicine: MedicineEntity,
    val time: ScheduledTime,
    val status: CellStatus
)

enum class CellStatus {
    SCHEDULED,
    CONFIRMED,
    LATE,
    MISSED,
    EMPTY
}

data class HistoryItem(
    val medicineId: Long,
    val medicineName: String,
    val medicineType: MedicineType,
    val date: String,
    val scheduledHour: Int,
    val scheduledMinute: Int,
    val confirmedAt: Long?,
    val isLate: Boolean,
    val isMissed: Boolean
)

class MedicineRepository(
    private val medicineDao: MedicineDao,
    private val doseLogDao: DoseLogDao
) {

    suspend fun getAllMedicines(): List<MedicineEntity> = medicineDao.getAll()

    suspend fun getAllActiveMedicines(): List<MedicineEntity> = medicineDao.getAllActive()

    suspend fun getMedicineById(id: Long): MedicineEntity? = medicineDao.getById(id)

    suspend fun saveMedicine(medicine: MedicineEntity): Long = medicineDao.upsert(medicine)

    suspend fun deleteMedicine(id: Long) = medicineDao.delete(id)

    suspend fun setMedicineActive(id: Long, active: Boolean) = medicineDao.setActive(id, active)

    suspend fun confirmDose(
        medicineId: Long,
        date: String,
        scheduledHour: Int,
        scheduledMinute: Int,
        confirmedAt: Long = System.currentTimeMillis()
    ) {
        doseLogDao.upsert(
            DoseLogEntity(
                medicineId = medicineId,
                date = date,
                scheduledHour = scheduledHour,
                scheduledMinute = scheduledMinute,
                confirmedAt = confirmedAt
            )
        )
    }

    suspend fun getDoseLogsForDate(date: String): List<DoseLogEntity> =
        doseLogDao.getByDate(date)

    suspend fun getDoseLogsByMedicine(medicineId: Long, limit: Int = 30): List<DoseLogEntity> =
        doseLogDao.getRecentByMedicine(medicineId, limit)

    suspend fun getDoseLogsByDateRange(startDate: String, endDate: String): List<DoseLogEntity> =
        doseLogDao.getByDateRange(startDate, endDate)

    fun calculateSchedules(medicine: MedicineEntity): List<ScheduledTime> {
        return medicine.calculateSchedules()
    }

    fun calculateAllSchedulesWithConcurrency(
        medicines: List<MedicineEntity>
    ): Map<String, List<Pair<MedicineEntity, ScheduledTime>>> {
        val hourMap = mutableMapOf<Int, MutableList<MedicineEntity>>()

        for (medicine in medicines) {
            if (!medicine.isActive) continue
            val schedules = calculateSchedules(medicine)
            for (schedule in schedules) {
                hourMap.getOrPut(schedule.hour) { mutableListOf() }.add(medicine)
            }
        }

        val result = mutableMapOf<String, List<Pair<MedicineEntity, ScheduledTime>>>()

        for ((hour, medsAtHour) in hourMap) {
            val sorted = medsAtHour.sortedWith(
                compareBy<MedicineEntity> { it.type == MedicineType.SALEP }
                    .thenBy { it.name }
            )

            val scheduledPairs = sorted.mapIndexed { index, med ->
                val timeKey = String.format("%02d:%02d", hour, index * 5)
                med to ScheduledTime(hour, index * 5)
            }

            result[String.format("%02d:%02d", hour, 0)] = scheduledPairs
        }

        return result
    }

    fun getTodayDate(): String {
        return LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    fun getCurrentHour(): Int {
        return LocalTime.now().hour
    }
}
