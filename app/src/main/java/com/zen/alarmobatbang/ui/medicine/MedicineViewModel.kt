package com.zen.alarmobatbang.ui.medicine

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.data.entity.MedicineEntity
import com.zen.alarmobatbang.data.entity.MedicineType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MedicineViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as App
    private val repository = app.repository

    val medicines = MutableLiveData<List<MedicineEntity>>(emptyList())

    init {
        loadMedicines()
    }

    fun loadMedicines() {
        CoroutineScope(Dispatchers.IO).launch {
            val list = repository.getAllMedicines()
            withContext(Dispatchers.Main) {
                medicines.value = list
            }
        }
    }

    fun toggleActive(medicine: MedicineEntity) {
        CoroutineScope(Dispatchers.IO).launch {
            repository.setMedicineActive(medicine.id, !medicine.isActive)
            loadMedicines()
        }
    }

    fun deleteMedicine(medicine: MedicineEntity) {
        CoroutineScope(Dispatchers.IO).launch {
            repository.deleteMedicine(medicine.id)
            loadMedicines()
        }
    }

    fun saveMedicine(
        name: String,
        type: MedicineType,
        frequency: Int,
        intervalHours: Int?,
        dose: String,
        startHour: Int,
        existingId: Long = 0
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val medicine = MedicineEntity(
                id = existingId,
                name = name,
                type = type,
                frequency = frequency,
                intervalHours = intervalHours,
                doseDescription = dose,
                startHour = startHour
            )
            repository.saveMedicine(medicine)
            loadMedicines()
        }
    }
}
