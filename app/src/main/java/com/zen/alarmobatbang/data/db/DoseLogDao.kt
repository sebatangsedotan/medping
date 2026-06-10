package com.zen.alarmobatbang.data.db

import androidx.room.*
import com.zen.alarmobatbang.data.entity.DoseLogEntity

@Dao
interface DoseLogDao {

    @Query("SELECT * FROM dose_logs WHERE date = :date ORDER BY scheduledHour ASC, scheduledMinute ASC")
    suspend fun getByDate(date: String): List<DoseLogEntity>

    @Query("SELECT * FROM dose_logs WHERE medicineId = :medicineId AND date = :date")
    suspend fun getByMedicineAndDate(medicineId: Long, date: String): List<DoseLogEntity>

    @Query("SELECT * FROM dose_logs WHERE medicineId = :medicineId ORDER BY date DESC, scheduledHour DESC LIMIT :limit")
    suspend fun getRecentByMedicine(medicineId: Long, limit: Int = 30): List<DoseLogEntity>

    @Query("SELECT * FROM dose_logs WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC, scheduledHour ASC")
    suspend fun getByDateRange(startDate: String, endDate: String): List<DoseLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: DoseLogEntity)

    @Query("SELECT * FROM dose_logs WHERE medicineId = :medicineId AND date = :date AND scheduledHour = :hour AND scheduledMinute = :minute LIMIT 1")
    suspend fun getSpecific(medicineId: Long, date: String, hour: Int, minute: Int): DoseLogEntity?
}
