package com.zen.alarmobatbang.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.R
import com.zen.alarmobatbang.data.entity.MedicineType
import com.zen.alarmobatbang.databinding.FragmentHistoryBinding
import com.zen.alarmobatbang.databinding.ItemHistoryBinding

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: HistoryViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val app = requireActivity().application as App
        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[HistoryViewModel::class.java]

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())

        observeData()
    }

    private fun observeData() {
        viewModel.historyItems.observe(viewLifecycleOwner) { items ->
            if (items.isEmpty()) {
                binding.recyclerView.visibility = View.GONE
                binding.emptyText.visibility = View.VISIBLE
            } else {
                binding.recyclerView.visibility = View.VISIBLE
                binding.emptyText.visibility = View.GONE
                binding.recyclerView.adapter = HistoryAdapter(items)
            }
        }

        viewModel.compliancePercent.observe(viewLifecycleOwner) { percent ->
            binding.complianceText.text = "Kepatuhan: $percent%"
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadHistory()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = HistoryFragment()
    }
}

class HistoryAdapter(private val items: List<HistoryItem>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    class ViewHolder(private val binding: ItemHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HistoryItem) {
            binding.medicineNameText.text = item.medicineName
            binding.dateTimeText.text = "${item.date} · ${String.format("%02d:%02d", item.scheduledHour, item.scheduledMinute)}"
            binding.statusText.text = item.status

            val ctx = binding.root.context
            val dotDrawable = when {
                item.status == "Terlewat" -> R.drawable.dot_missed
                item.medicineType == MedicineType.TETES -> R.drawable.dot_tetes
                else -> R.drawable.dot_salep
            }
            binding.statusDot.setBackgroundResource(dotDrawable)

            val statusColor = when (item.status) {
                "Tepat Waktu" -> R.color.dot_salep
                "Terlambat" -> android.R.color.holo_orange_light
                "Terlewat" -> R.color.dot_missed_border
                else -> R.color.text_secondary
            }
            binding.statusText.setTextColor(ContextCompat.getColor(ctx, statusColor))
        }
    }
}
