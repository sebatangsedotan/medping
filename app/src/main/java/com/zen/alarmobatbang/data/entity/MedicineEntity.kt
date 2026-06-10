package com.zen.alarmobatbang.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.zen.alarmobatbang.data.repository.ScheduledTime

enum class MedicineType { TETES, SALEP }

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: MedicineType,
    val frequency: Int,
    val intervalHours: Int? = null,
    val doseDescription: String,
    val startHour: Int = 9,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun calculateSchedules(): List<ScheduledTime> {
        val schedules = mutableListOf<ScheduledTime>()
        var hour = startHour

        repeat(frequency) { i ->
            val actualHour = hour % 24
            schedules.add(ScheduledTime(actualHour, 0))
            if (intervalHours != null) {
                hour += intervalHours
            } else {
                hour += 12 / (frequency - 1).coerceAtLeast(1)
            }
        }
        return schedules
    }
}
