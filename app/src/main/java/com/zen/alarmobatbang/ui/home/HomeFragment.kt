package com.zen.alarmobatbang.ui.home

import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.R
import com.zen.alarmobatbang.data.entity.MedicineType
import com.zen.alarmobatbang.data.repository.CellStatus
import com.zen.alarmobatbang.databinding.BottomSheetConfirmBinding
import com.zen.alarmobatbang.databinding.FragmentHomeBinding
import com.zen.alarmobatbang.databinding.ItemScheduleMedicineBinding
import com.zen.alarmobatbang.databinding.ItemScheduleTimeBlockBinding
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: HomeViewModel
    private lateinit var adapter: TimeSlotAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val app = requireActivity().application as App
        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[HomeViewModel::class.java]

        setupRecyclerView()
        observeData()
    }

    private fun setupRecyclerView() {
        adapter = TimeSlotAdapter(
            onMedicineClick = { medicine ->
                if (medicine.status == CellStatus.SCHEDULED || medicine.status == CellStatus.MISSED) {
                    showConfirmBottomSheet(medicine)
                }
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    private fun observeData() {
        viewModel.timeSlots.observe(viewLifecycleOwner) { slots ->
            adapter.submitList(slots)
            binding.emptyState.visibility = if (slots.isEmpty()) View.VISIBLE else View.GONE
            binding.recyclerView.visibility = if (slots.isEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            // loading state handled implicitly by data refresh
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun showConfirmBottomSheet(medicine: MedicineSlot) {
        val bottomSheet = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetConfirmBinding.inflate(layoutInflater)
        bottomSheet.setContentView(sheetBinding.root)

        sheetBinding.medicineName.text = medicine.name
        sheetBinding.medicineDose.text = medicine.dose

        val dotRes = if (medicine.type == MedicineType.TETES) R.drawable.dot_tetes else R.drawable.dot_salep
        sheetBinding.medicineTypeIndicator.setBackgroundResource(dotRes)

        val timeStr = String.format("%02d:%02d", medicine.scheduledHour, medicine.scheduledMinute)
        sheetBinding.scheduledTime.text = timeStr

        val now = java.util.Calendar.getInstance()
        sheetBinding.actualTime.text = String.format(
            "%02d:%02d",
            now.get(java.util.Calendar.HOUR_OF_DAY),
            now.get(java.util.Calendar.MINUTE)
        )

        val schedCal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, medicine.scheduledHour)
            set(java.util.Calendar.MINUTE, medicine.scheduledMinute)
            set(java.util.Calendar.SECOND, 0)
        }
        val diffMinutes = ((now.timeInMillis - schedCal.timeInMillis) / 60000).coerceAtLeast(0)
        if (diffMinutes > 30) {
            sheetBinding.lateWarning.visibility = View.VISIBLE
            sheetBinding.lateWarning.text = getString(R.string.late_warning, diffMinutes)
        }

        sheetBinding.confirmButton.setOnClickListener {
            lifecycleScope.launch {
                viewModel.confirmDose(
                    medicine.medicineId,
                    medicine.scheduledHour,
                    medicine.scheduledMinute
                )
            }
            bottomSheet.dismiss()
        }

        bottomSheet.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = HomeFragment()
    }
}

class TimeSlotAdapter(
    private val onMedicineClick: (MedicineSlot) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_SLOT = 1
    }

    private var slots = listOf<TimeSlot>()

    fun submitList(list: List<TimeSlot>) {
        slots = list
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return if (position == 0) TYPE_HEADER else TYPE_SLOT
    }

    override fun getItemCount(): Int {
        return if (slots.isEmpty()) 0 else slots.size + 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_HEADER -> HeaderHolder.create(parent)
            TYPE_SLOT -> TimeSlotHolder.create(parent, onMedicineClick)
            else -> throw IllegalArgumentException()
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is TimeSlotHolder -> holder.bind(slots[position - 1], position == itemCount - 1)
            is HeaderHolder -> { /* no-op */ }
        }
    }
}

class TimeSlotHolder(
    private val binding: ItemScheduleTimeBlockBinding,
    private val onMedicineClick: (MedicineSlot) -> Unit
) : RecyclerView.ViewHolder(binding.root) {

    fun bind(timeSlot: TimeSlot, isLast: Boolean) {
        val ctx = binding.root.context

        binding.timeText.text = String.format("%02d:%02d", timeSlot.hour, timeSlot.minute)

        if (timeSlot.isCurrent) {
            binding.timeText.setTextColor(ContextCompat.getColor(ctx, R.color.dot_tetes))
            binding.timelineDot.setBackgroundResource(R.drawable.dot_tetes)
        } else {
            binding.timeText.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
            binding.timelineDot.setBackgroundResource(R.drawable.dot_empty)
        }

        binding.timelineLine.visibility = if (isLast) View.INVISIBLE else View.VISIBLE

        binding.medicineContainer.removeAllViews()

        for (medicine in timeSlot.medicines) {
            val itemBinding = ItemScheduleMedicineBinding.inflate(
                LayoutInflater.from(ctx), binding.medicineContainer, false
            )

            itemBinding.nameText.text = medicine.name
            itemBinding.doseText.text = medicine.dose

            val dotDrawable = when (medicine.type) {
                MedicineType.TETES -> R.drawable.dot_tetes
                MedicineType.SALEP -> R.drawable.dot_salep
            }

            when (medicine.status) {
                CellStatus.CONFIRMED, CellStatus.LATE -> {
                    itemBinding.dotBg.setBackgroundResource(dotDrawable)
                    itemBinding.checkmark.visibility = View.VISIBLE
                    itemBinding.statusBadge.visibility = View.GONE
                    itemBinding.nameText.paintFlags =
                        itemBinding.nameText.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                }
                CellStatus.SCHEDULED -> {
                    itemBinding.dotBg.setBackgroundResource(dotDrawable)
                    itemBinding.checkmark.visibility = View.GONE
                    itemBinding.statusBadge.visibility = View.GONE
                    itemBinding.nameText.paintFlags =
                        itemBinding.nameText.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                }
                CellStatus.MISSED -> {
                    itemBinding.dotBg.setBackgroundResource(R.drawable.dot_missed)
                    itemBinding.checkmark.visibility = View.GONE
                    itemBinding.statusBadge.visibility = View.VISIBLE
                    itemBinding.statusBadge.text = "Terlewat"
                    itemBinding.statusBadge.setBackgroundColor(
                        ContextCompat.getColor(ctx, R.color.dot_missed_border)
                    )
                    itemBinding.nameText.paintFlags =
                        itemBinding.nameText.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                }
                else -> {}
            }

            itemBinding.root.setOnClickListener {
                onMedicineClick(medicine)
            }

            if (medicine.status == CellStatus.CONFIRMED || medicine.status == CellStatus.LATE) {
                itemBinding.root.alpha = 0.6f
                itemBinding.root.isClickable = false
            } else {
                itemBinding.root.alpha = 1f
                itemBinding.root.isClickable = true
            }

            binding.medicineContainer.addView(itemBinding.root)
        }
    }

    companion object {
        fun create(parent: ViewGroup, onMedicineClick: (MedicineSlot) -> Unit): TimeSlotHolder {
            val binding = ItemScheduleTimeBlockBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return TimeSlotHolder(binding, onMedicineClick)
        }
    }
}

class HeaderHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

    companion object {
        fun create(parent: ViewGroup): HeaderHolder {
            val header = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, 0, 0, 14.dpToPx(parent.context))
            }

            val titleRow = LinearLayout(parent.context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(4, 2, 4, 2)
            }

            val title = TextView(parent.context).apply {
                text = "Jadwal Hari Ini"
                setTextColor(ContextCompat.getColor(parent.context, R.color.text_primary))
                textSize = 16f
                setTypeface(null, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            titleRow.addView(title)

            val dateText = TextView(parent.context).apply {
                val cal = java.util.Calendar.getInstance()
                val months = arrayOf(
                    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
                    "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
                )
                text = "${cal.get(java.util.Calendar.DAY_OF_MONTH)} ${months[cal.get(java.util.Calendar.MONTH)]} ${cal.get(java.util.Calendar.YEAR)}"
                setTextColor(ContextCompat.getColor(parent.context, R.color.text_secondary))
                textSize = 11f
                setPadding(6, 0, 0, 0)
            }
            titleRow.addView(dateText)
            header.addView(titleRow)

            val legend = LinearLayout(parent.context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(10, 2, 4, 2)
                gravity = android.view.Gravity.CENTER_VERTICAL
            }

            legend.addView(createLegendDot(parent.context, R.drawable.dot_tetes, "Tetes"))
            legend.addView(View(parent.context).apply {
                layoutParams = LinearLayout.LayoutParams(12.dpToPx(parent.context), 1)
            })
            legend.addView(createLegendDot(parent.context, R.drawable.dot_salep, "Salep"))

            header.addView(legend)

            return HeaderHolder(header)
        }

        private fun createLegendDot(c: android.content.Context, drawableRes: Int, label: String): View {
            val row = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
            }
            val dot = View(c).apply {
                layoutParams = LinearLayout.LayoutParams(8.dpToPx(c), 8.dpToPx(c))
                setBackgroundResource(drawableRes)
            }
            row.addView(dot)
            val tv = TextView(c).apply {
                text = " $label"
                setTextColor(ContextCompat.getColor(c, R.color.text_secondary))
                textSize = 11f
            }
            row.addView(tv)
            return row
        }

        private fun Int.dpToPx(c: android.content.Context): Int {
            return (this * c.resources.displayMetrics.density).toInt()
        }
    }
}
