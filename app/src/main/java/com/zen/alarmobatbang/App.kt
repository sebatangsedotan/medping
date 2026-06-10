package com.zen.alarmobatbang

import android.app.Application
import com.zen.alarmobatbang.data.db.AppDatabase
import com.zen.alarmobatbang.data.entity.MedicineEntity
import com.zen.alarmobatbang.data.entity.MedicineType
import com.zen.alarmobatbang.data.repository.MedicineRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class App : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var repository: MedicineRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        repository = MedicineRepository(database.medicineDao(), database.doseLogDao())
        seedIfEmpty()
    }

    private fun seedIfEmpty() {
        CoroutineScope(Dispatchers.IO).launch {
            val existing = repository.getAllMedicines()
            if (existing.isEmpty()) {
                val seeds = listOf(
                    MedicineEntity(
                        name = "FLOXA ED BTL",
                        type = MedicineType.TETES,
                        frequency = 8,
                        intervalHours = 2,
                        doseDescription = "1 tetes",
                        startHour = 9
                    ),
                    MedicineEntity(
                        name = "LYTREES ED TUBE MD",
                        type = MedicineType.TETES,
                        frequency = 6,
                        intervalHours = 3,
                        doseDescription = "1 tetes",
                        startHour = 9
                    ),
                    MedicineEntity(
                        name = "TOBROSON ED TUBE MD",
                        type = MedicineType.TETES,
                        frequency = 4,
                        intervalHours = 4,
                        doseDescription = "1 tetes",
                        startHour = 9
                    ),
                    MedicineEntity(
                        name = "ERLAMICETINE ED TUBE",
                        type = MedicineType.SALEP,
                        frequency = 3,
                        intervalHours = null,
                        doseDescription = "1 oles",
                        startHour = 9
                    )
                )
                seeds.forEach { repository.saveMedicine(it) }
            }
        }
    }
}
