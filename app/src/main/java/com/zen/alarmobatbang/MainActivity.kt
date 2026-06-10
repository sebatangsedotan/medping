package com.zen.alarmobatbang

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zen.alarmobatbang.databinding.ActivityMainBinding
import com.zen.alarmobatbang.notification.AlarmNotificationHelper
import com.zen.alarmobatbang.scheduler.AlarmScheduler
import com.zen.alarmobatbang.ui.history.HistoryFragment
import com.zen.alarmobatbang.ui.home.HomeFragment
import com.zen.alarmobatbang.ui.medicine.MedicineListFragment
import com.zen.alarmobatbang.ui.settings.SettingsFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        scheduleAlarms()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        AlarmNotificationHelper.createChannel(this)

        setupBottomNavigation()

        if (savedInstanceState == null) {
            loadFragment(HomeFragment.newInstance())
        }

        requestPermissions()
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_jadwal -> loadFragment(HomeFragment.newInstance())
                R.id.nav_obat -> loadFragment(MedicineListFragment.newInstance())
                R.id.nav_riwayat -> loadFragment(HistoryFragment.newInstance())
                R.id.nav_pengaturan -> loadFragment(SettingsFragment.newInstance())
            }
            true
        }

        binding.bottomNavigation.setOnItemReselectedListener {
            // ignored
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Izin Notifikasi")
                    .setMessage("Aplikasi ini memerlukan izin notifikasi agar dapat mengingatkan jadwal konsumsi obat Anda.")
                    .setPositiveButton("Izinkan") { _, _ ->
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    .setNegativeButton("Nanti") { _, _ -> }
                    .show()
                return
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Izin Alarm Tepat")
                    .setMessage("Agar alarm obat berbunyi tepat waktu, diperlukan izin alarm. Silakan aktifkan di pengaturan.")
                    .setPositiveButton("Buka Pengaturan") { _, _ ->
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:$packageName")
                        }
                        startActivity(intent)
                    }
                    .setNegativeButton("Nanti") { _, _ -> }
                    .show()
            }
        }

        scheduleAlarms()
    }

    private fun scheduleAlarms() {
        val app = application as App
        AlarmScheduler.scheduleDailyAlarms(this, app.repository)
    }
}
