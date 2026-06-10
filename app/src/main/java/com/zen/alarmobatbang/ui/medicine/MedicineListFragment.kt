package com.zen.alarmobatbang.ui.medicine

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zen.alarmobatbang.App
import com.zen.alarmobatbang.R
import com.zen.alarmobatbang.data.entity.MedicineEntity
import com.zen.alarmobatbang.data.entity.MedicineType
import com.zen.alarmobatbang.databinding.FragmentMedicineListBinding
import com.zen.alarmobatbang.databinding.ItemMedicineBinding

class MedicineListFragment : Fragment() {

    private var _binding: FragmentMedicineListBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: MedicineViewModel
    private lateinit var adapter: MedicineAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMedicineListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val app = requireActivity().application as App
        viewModel = ViewModelProvider(
            this,
            ViewModelProvider.AndroidViewModelFactory(app)
        )[MedicineViewModel::class.java]

        setupRecyclerView()
        setupFab()
        observeData()
    }

    private fun setupRecyclerView() {
        adapter = MedicineAdapter(
            onItemClick = { medicine ->
                openForm(medicine)
            },
            onToggle = { medicine ->
                viewModel.toggleActive(medicine)
                viewModel.loadMedicines()
            },
            onDelete = { medicine ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(medicine.name)
                    .setMessage(R.string.delete_confirm)
                    .setPositiveButton(R.string.delete) { _: DialogInterface, _: Int ->
                        viewModel.deleteMedicine(medicine)
                        viewModel.loadMedicines()
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    private fun setupFab() {
        binding.fabAdd.setOnClickListener {
            openForm(null)
        }
    }

    private fun openForm(medicine: MedicineEntity?) {
        val form = MedicineFormFragment.newInstance(medicine?.id ?: 0)
        form.setOnSavedListener {
            viewModel.loadMedicines()
        }
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, form)
            .addToBackStack(null)
            .commit()
    }

    private fun observeData() {
        viewModel.medicines.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadMedicines()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = MedicineListFragment()
    }
}

class MedicineAdapter(
    private val onItemClick: (MedicineEntity) -> Unit,
    private val onToggle: (MedicineEntity) -> Unit,
    private val onDelete: (MedicineEntity) -> Unit
) : RecyclerView.Adapter<MedicineAdapter.ViewHolder>() {

    private var items = listOf<MedicineEntity>()

    fun submitList(list: List<MedicineEntity>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMedicineBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(private val binding: ItemMedicineBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(medicine: MedicineEntity) {
            binding.nameText.text = medicine.name

            val infoDetail = if (medicine.intervalHours != null) {
                "${medicine.frequency}× · ${medicine.intervalHours}jam · ${medicine.doseDescription}"
            } else {
                "${medicine.frequency}× · ${medicine.doseDescription}"
            }
            binding.infoText.text = infoDetail

            if (!medicine.isActive) {
                binding.nameText.paintFlags =
                    binding.nameText.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                binding.infoText.paintFlags =
                    binding.infoText.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                binding.nameText.paintFlags =
                    binding.nameText.paintFlags and android.graphics.Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.infoText.paintFlags =
                    binding.infoText.paintFlags and android.graphics.Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            binding.typeDot.setBackgroundResource(
                if (medicine.type == MedicineType.TETES) R.drawable.dot_tetes else R.drawable.dot_salep
            )

            binding.activeSwitch.isChecked = medicine.isActive
            binding.activeSwitch.setOnCheckedChangeListener(null)
            binding.activeSwitch.setOnCheckedChangeListener { _, _ ->
                onToggle(medicine)
            }

            binding.root.setOnClickListener {
                onItemClick(medicine)
            }

            binding.root.setOnLongClickListener {
                onDelete(medicine)
                true
            }
        }
    }
}
