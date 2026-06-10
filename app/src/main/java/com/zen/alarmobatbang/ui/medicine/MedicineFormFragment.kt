package com.zen.alarmobatbang.ui.medicine

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.R
import com.zen.alarmobatbang.data.entity.MedicineEntity
import com.zen.alarmobatbang.data.entity.MedicineType
import com.zen.alarmobatbang.databinding.FragmentMedicineFormBinding

class MedicineFormFragment : Fragment() {

    private var _binding: FragmentMedicineFormBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: MedicineViewModel
    private var editingId: Long = 0
    private var selectedType: MedicineType = MedicineType.TETES
    private var onSavedListener: (() -> Unit)? = null

    fun setOnSavedListener(listener: () -> Unit) {
        onSavedListener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMedicineFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val app = requireActivity().application as App
        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[MedicineViewModel::class.java]

        editingId = arguments?.getLong("medicine_id") ?: 0

        setupTypeButtons()
        setupSaveButton()

        if (editingId > 0) {
            loadMedicineData()
        }
    }

    private fun setupTypeButtons() {
        binding.typeTetes.setOnClickListener {
            selectType(MedicineType.TETES)
        }
        binding.typeSalep.setOnClickListener {
            selectType(MedicineType.SALEP)
            binding.intervalInputLayout.visibility = View.GONE
        }
        selectType(selectedType)
    }

    private fun selectType(type: MedicineType) {
        selectedType = type
        val tetesColor = if (type == MedicineType.TETES)
            ContextCompat.getColor(requireContext(), R.color.dot_tetes)
        else
            ContextCompat.getColor(requireContext(), R.color.text_secondary)

        val salepColor = if (type == MedicineType.SALEP)
            ContextCompat.getColor(requireContext(), R.color.dot_salep)
        else
            ContextCompat.getColor(requireContext(), R.color.text_secondary)

        binding.typeTetes.setStrokeColor(
            ContextCompat.getColorStateList(requireContext(), if (type == MedicineType.TETES) R.color.dot_tetes else R.color.text_secondary)
        )
        binding.typeTetes.setTextColor(tetesColor)
        binding.typeSalep.setTextColor(salepColor)

        if (type == MedicineType.TETES) {
            binding.intervalInputLayout.visibility = View.VISIBLE
        } else {
            binding.intervalInputLayout.visibility = View.GONE
        }
    }

    private fun setupSaveButton() {
        binding.saveButton.setOnClickListener {
            val name = binding.nameInput.text?.toString()?.trim() ?: ""
            val freqStr = binding.frequencyInput.text?.toString()?.trim() ?: ""
            val intervalStr = binding.intervalInput.text?.toString()?.trim()
            val dose = binding.doseInput.text?.toString()?.trim() ?: ""
            val startStr = binding.startHourInput.text?.toString()?.trim() ?: ""

            if (name.isEmpty() || freqStr.isEmpty() || dose.isEmpty() || startStr.isEmpty()) {
                Toast.makeText(requireContext(), "Semua field harus diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val frequency = freqStr.toIntOrNull() ?: 0
            val startHour = startStr.toIntOrNull() ?: 9
            val intervalHours = if (selectedType == MedicineType.TETES) {
                intervalStr?.takeIf { it.isNotEmpty() }?.toIntOrNull()
            } else null

            if (frequency <= 0) {
                Toast.makeText(requireContext(), "Frekuensi harus > 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.saveMedicine(name, selectedType, frequency, intervalHours, dose, startHour, editingId)
            onSavedListener?.invoke()
            parentFragmentManager.popBackStack()
        }
    }

    private fun loadMedicineData() {
        viewModel.medicines.observe(viewLifecycleOwner) { list ->
            val medicine = list.find { it.id == editingId } ?: return@observe
            binding.nameInput.setText(medicine.name)
            binding.frequencyInput.setText(medicine.frequency.toString())
            binding.intervalInput.setText(medicine.intervalHours?.toString() ?: "")
            binding.doseInput.setText(medicine.doseDescription)
            binding.startHourInput.setText(medicine.startHour.toString())
            selectType(medicine.type)
        }
        viewModel.loadMedicines()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(medicineId: Long): MedicineFormFragment {
            val fragment = MedicineFormFragment()
            fragment.arguments = Bundle().apply {
                putLong("medicine_id", medicineId)
            }
            return fragment
        }
    }
}
