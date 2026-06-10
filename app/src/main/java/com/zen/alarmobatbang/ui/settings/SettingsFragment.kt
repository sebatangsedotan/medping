package com.zen.alarmobatbang.ui.settings

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.zen.alarmobatbang.R
import com.zen.alarmobatbang.databinding.FragmentSettingsBinding

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)

        binding.disableAlarmsSwitch.isChecked = prefs.getBoolean("alarms_disabled", false)
        binding.disableAlarmsSwitch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("alarms_disabled", checked).apply()
        }

        val snoozeDuration = prefs.getInt("snooze_minutes", 10)
        highlightSnoozeButton(snoozeDuration)

        binding.snooze5.setOnClickListener {
            prefs.edit().putInt("snooze_minutes", 5).apply()
            highlightSnoozeButton(5)
        }

        binding.snooze10.setOnClickListener {
            prefs.edit().putInt("snooze_minutes", 10).apply()
            highlightSnoozeButton(10)
        }

        binding.snooze15.setOnClickListener {
            prefs.edit().putInt("snooze_minutes", 15).apply()
            highlightSnoozeButton(15)
        }
    }

    private fun highlightSnoozeButton(minutes: Int) {
        val ctx = requireContext()
        val activeColor = ContextCompat.getColor(ctx, R.color.dot_tetes)
        val inactiveColor = ContextCompat.getColor(ctx, R.color.text_secondary)

        binding.snooze5.setTextColor(if (minutes == 5) activeColor else inactiveColor)
        binding.snooze10.setTextColor(if (minutes == 10) activeColor else inactiveColor)
        binding.snooze15.setTextColor(if (minutes == 15) activeColor else inactiveColor)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = SettingsFragment()
    }
}
