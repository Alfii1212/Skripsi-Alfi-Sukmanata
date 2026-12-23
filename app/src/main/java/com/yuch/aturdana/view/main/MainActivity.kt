package com.yuch.aturdana.view.main

import com.yuch.aturdana.ui.MotionDialogBuilder
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.yuch.aturdana.ui.MotionActivity
import com.yuch.aturdana.ui.navigateToTab
import com.yuch.aturdana.ui.TabFocusMotion
import androidx.work.*
import com.google.firebase.auth.FirebaseAuth
import com.yuch.aturdana.R
import com.yuch.aturdana.data.ReminderScheduler
import com.yuch.aturdana.databinding.ActivityMainBinding
import com.yuch.aturdana.view.AddActivity
import com.yuch.aturdana.worker.AiWorker
import java.util.concurrent.TimeUnit

class MainActivity : MotionActivity() {

    override val animateEntrance = false
    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var tabFocus: TabFocusMotion

    private var doubleBackToExitPressedOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupAction()

        // service reminder + AI background
        if (isNetworkAvailable()) {
            ReminderScheduler.schedule(this)

            createNotificationChannels()

            // 🔥 PRO MAX (AUTO AI BACKGROUND)
            startAiWorker()

        } else {
            showNoInternetDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::tabFocus.isInitialized) tabFocus.align()
    }

    override fun onDestroy() {
        if (::tabFocus.isInitialized) tabFocus.dispose()
        super.onDestroy()
    }

    override fun onBackPressed() {
        val navHost = supportFragmentManager.findFragmentById(
            R.id.nav_host_fragment_activity_main
        ) as androidx.navigation.fragment.NavHostFragment
        val navController = navHost.navController
        if (navController.currentDestination?.id == R.id.aiFragment) {
            navController.popBackStack()
            return
        }
        if (navController.currentDestination?.id != R.id.homeFragment) {
            binding.bottomNavigation.selectedItemId = R.id.homeFragment
            return
        }
        if (doubleBackToExitPressedOnce) {
            super.onBackPressed()
            finishAffinity()
            return
        }

        doubleBackToExitPressedOnce = true
        Toast.makeText(this, "Tekan sekali lagi untuk keluar", Toast.LENGTH_SHORT).show()

        Handler(Looper.getMainLooper()).postDelayed({
            doubleBackToExitPressedOnce = false
        }, 2000)
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            @Suppress("DEPRECATION")
            val networkInfo = connectivityManager.activeNetworkInfo
            return networkInfo != null && networkInfo.isConnected
        }
    }

    private fun showNoInternetDialog() {
        MotionDialogBuilder(this)
            .setTitle("Tidak Ada Koneksi Internet")
            .setMessage("Periksa koneksi agar data keuangan dapat diperbarui.")
            .setPositiveButton("Lanjutkan") { dialog, _ -> dialog.dismiss() }
            .setCancelable(true)
            .show()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "BUDGET_NOTIFICATIONS",
                "Notifikasi Anggaran",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi untuk pembaruan anggaran"
            }

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    // 🔥 WORKMANAGER (AI AUTO JALAN)
    private fun startAiWorker() {

        val workRequest = PeriodicWorkRequestBuilder<AiWorker>(
            1, TimeUnit.DAYS
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "ai_finance_check",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    private fun setupAction() {
        val navHost = supportFragmentManager.findFragmentById(
            R.id.nav_host_fragment_activity_main
        ) as androidx.navigation.fragment.NavHostFragment
        val navController = navHost.navController

        tabFocus = TabFocusMotion(binding.bottomNavigation, binding.navigationFocus)
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.nav_add) {
                startActivity(Intent(this, AddActivity::class.java))
                false
            } else {
                val navigated = navController.navigateToTab(item.itemId, this)
                if (navigated) binding.bottomNavigation.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                navigated
            }
        }
        binding.bottomNavigation.setOnItemReselectedListener { item ->
            if (item.itemId != R.id.nav_add && navController.currentDestination?.id != item.itemId) {
                navController.navigateToTab(item.itemId, this)
            }
        }
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val selectedId = if (destination.id == R.id.aiFragment) R.id.homeFragment else destination.id
            binding.bottomNavigation.menu.findItem(selectedId)?.isChecked = true
            tabFocus.select(selectedId)
        }
    }
}
