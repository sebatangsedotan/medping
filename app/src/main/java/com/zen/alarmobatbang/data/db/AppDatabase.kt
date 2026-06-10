package com.zen.alarmobatbang.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.zen.alarmobatbang.data.entity.DoseLogEntity
import com.zen.alarmobatbang.data.entity.MedicineEntity

@Database(
    entities = [MedicineEntity::class, DoseLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun medicineDao(): MedicineDao
    abstract fun doseLogDao(): DoseLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "alarm_obat_bang.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
