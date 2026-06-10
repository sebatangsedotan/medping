package com.zen.alarmobatbang.data.db

import androidx.room.*
import com.zen.alarmobatbang.data.entity.MedicineEntity

@Dao
interface MedicineDao {

    @Query("SELECT * FROM medicines ORDER BY type ASC, name ASC")
    suspend fun getAll(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE isActive = 1 ORDER BY type ASC, name ASC")
    suspend fun getAllActive(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :id")
    suspend fun getById(id: Long): MedicineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(medicine: MedicineEntity): Long

    @Query("UPDATE medicines SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun delete(id: Long)
}
