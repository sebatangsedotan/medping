package com.zen.alarmobatbang.data.entity

import androidx.room.Entity

enum class DoseStatus {
    PENDING,
    CONFIRMED,
    LATE;
}

@Entity(
    tableName = "dose_logs",
    primaryKeys = ["medicineId", "date", "scheduledHour", "scheduledMinute"]
)
data class DoseLogEntity(
    val medicineId: Long,
    val date: String,
    val scheduledHour: Int,
    val scheduledMinute: Int,
    val confirmedAt: Long? = null
)
