package com.yuch.aturdana.view

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.yuch.aturdana.R
import com.yuch.aturdana.data.ReminderScheduler
import com.yuch.aturdana.data.RecurringSchedule
import com.yuch.aturdana.data.TransactionFilter
import com.yuch.aturdana.data.pref.ReminderModel
import com.yuch.aturdana.databinding.ActivityReminderAddBinding
import com.yuch.aturdana.ui.MotionActivity
import java.text.SimpleDateFormat
import java.util.*

class AddReminderActivity : MotionActivity() {
    private lateinit var binding: ActivityReminderAddBinding
    private val database get() = FirebaseDatabase.getInstance().reference
    private val userId get() = FirebaseAuth.getInstance().currentUser?.uid
    private lateinit var reminderId: String
    private val editing get() = intent.hasExtra("reminderId")
    private var saving = false
    private var loaded = false
    private var originalDate: String? = null
    private var anchorDay: Int? = null
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        updatePermissionButton()
        ReminderScheduler.schedule(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReminderAddBinding.inflate(layoutInflater)
        setContentView(binding.root)
        reminderId = intent.getStringExtra("reminderId") ?: savedInstanceState?.getString("reminder_id")
            ?: requireNotNull(database.child("reminders").push().key)
        loaded = savedInstanceState?.getBoolean("loaded") ?: !editing
        originalDate = savedInstanceState?.getString("original_date")
        anchorDay = savedInstanceState?.getInt("anchor_day")?.takeIf { it > 0 }
        binding.btnBack.setOnClickListener { finish() }
        binding.formTitle.text = if (editing) "Edit pengingat" else "Tambah pengingat"
        binding.reminderType.setAdapter(ArrayAdapter(this, R.layout.item_dropdown_category, listOf("Pengeluaran", "Pendapatan")))
        binding.reminderRepeat.setAdapter(ArrayAdapter(this, R.layout.item_dropdown_category, RecurringSchedule.repeatLabels.keys.toList()))
        binding.reminderDueDate.text = savedInstanceState?.getString("due_date") ?: RecurringSchedule.today()
        if (savedInstanceState == null) {
            binding.reminderType.setText("Pengeluaran", false)
            binding.reminderRepeat.setText("Sekali saja", false)
            binding.reminderDueDate.text = RecurringSchedule.today()
        }
        binding.reminderType.setOnItemClickListener { _, _, _, _ -> loadCategories(clear = true) }
        binding.reminderDueDate.setOnClickListener { if (!saving) openDatePicker() }
        binding.buttonSetReminder.setOnClickListener { save() }
        binding.buttonNotificationPermission.setOnClickListener {
            val asked = getPreferences(MODE_PRIVATE).getBoolean("notification_permission_requested", false)
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                (!asked || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
                getPreferences(MODE_PRIVATE).edit().putBoolean("notification_permission_requested", true).apply()
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else if (Build.VERSION.SDK_INT >= 26) {
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            } else {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            }
        }
        if (editing && !loaded) loadReminder()
        else binding.root.post { loadCategories(clear = savedInstanceState == null) }
    }

    override fun onResume() {
        super.onResume()
        updatePermissionButton()
    }

    private fun updatePermissionButton() {
        binding.buttonNotificationPermission.visibility = if (NotificationManagerCompat.from(this).areNotificationsEnabled()) View.GONE else View.VISIBLE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("due_date", binding.reminderDueDate.text.toString())
        outState.putString("reminder_id", reminderId)
        outState.putBoolean("loaded", loaded)
        outState.putString("original_date", originalDate)
        outState.putInt("anchor_day", anchorDay ?: 0)
        super.onSaveInstanceState(outState)
    }

    private fun loadCategories(clear: Boolean) {
        val uid = userId ?: return
        val type = binding.reminderType.text.toString()
        val fallback = if (type == "Pendapatan") "Pemasukan rutin" else "Tagihan"
        if (clear) binding.reminderCategory.setText(fallback, false)
        database.child("users").child(uid).child("categories").orderByChild("type").equalTo(type).get()
            .addOnSuccessListener { snapshot ->
                if (isDestroyed || binding.reminderType.text.toString() != type) return@addOnSuccessListener
                val names = (listOf(fallback, binding.reminderCategory.text.toString()) + snapshot.children.mapNotNull {
                    it.child("name").getValue(String::class.java)
                }).filter { it.isNotBlank() }.distinct()
                binding.reminderCategory.setAdapter(ArrayAdapter(this, R.layout.item_dropdown_category, names))
            }.addOnFailureListener {
                if (!isDestroyed) {
                    binding.reminderCategory.setAdapter(ArrayAdapter(this, R.layout.item_dropdown_category, listOf(fallback)))
                    toast("Kategori gagal dimuat. Kategori rutin tetap tersedia.")
                }
            }
    }

    private fun loadReminder() {
        setSaving(true)
        database.child("reminders").child(reminderId).get().addOnSuccessListener { snapshot ->
            if (isDestroyed) return@addOnSuccessListener
            val reminder = snapshot.getValue(ReminderModel::class.java)
            if (reminder == null || snapshot.child("user_id").getValue(String::class.java) != userId || reminder.status == "selesai") {
                toast("Pengingat tidak dapat diedit")
                finish()
                return@addOnSuccessListener
            }
            binding.etReminderDescription.setText(reminder.reminderDesc)
            binding.etReminderAmount.setMoneyValue(reminder.reminderAmount?.toDoubleOrNull() ?: 0.0)
            binding.reminderDueDate.text = reminder.reminderDate
            binding.reminderType.setText(reminder.type ?: "Pengeluaran", false)
            binding.reminderCategory.setText(reminder.category_id ?: "Tagihan", false)
            binding.reminderRepeat.setText(RecurringSchedule.repeatLabels.entries.firstOrNull { it.value == reminder.repeat }?.key ?: "Sekali saja", false)
            originalDate = reminder.reminderDate
            anchorDay = reminder.anchorDay
            loaded = true
            setSaving(false)
            loadCategories(false)
        }.addOnFailureListener { if (!isDestroyed) { toast("Gagal memuat pengingat"); finish() } }
    }

    private fun save() {
        if (saving || !loaded) return
        val uid = userId ?: return
        val description = binding.etReminderDescription.text.toString().trim()
        val amount = binding.etReminderAmount.getCleanDoubleValue().toDouble()
        val date = binding.reminderDueDate.text.toString()
        val type = binding.reminderType.text.toString()
        val category = binding.reminderCategory.text.toString().trim()
        val repeat = RecurringSchedule.repeatLabels[binding.reminderRepeat.text.toString()] ?: return
        if (description.isBlank()) { binding.etReminderDescription.error = "Nama harus diisi"; return }
        if (!amount.isFinite() || amount <= 0) { binding.etReminderAmount.error = "Jumlah harus lebih dari 0"; return }
        if (category.isBlank()) { binding.reminderCategory.error = "Pilih kategori"; return }
        if (TransactionFilter.dateTimestamp(date) == null) { toast("Pilih tanggal yang valid"); return }
        if (type !in listOf("Pendapatan", "Pengeluaran")) return
        val fields = mapOf<String, Any>("user_id" to uid, "reminderId" to reminderId, "reminderDesc" to description,
            "reminderAmount" to amount.toString(), "reminderDate" to date, "type" to type, "category_id" to category,
            "repeat" to repeat, "anchorDay" to (if (date == originalDate) anchorDay ?: date.take(2).toInt() else date.take(2).toInt()))
        setSaving(true)
        if (editing) {
            database.child("reminders").child(reminderId).runTransaction(object : Transaction.Handler {
                override fun doTransaction(current: MutableData): Transaction.Result {
                    if (current.value == null) return Transaction.success(current)
                    if (current.child("user_id").getValue(String::class.java) != uid ||
                        current.child("status").getValue(String::class.java) == "selesai" ||
                        current.child("reminderDate").getValue(String::class.java) != originalDate) return Transaction.abort()
                    fields.forEach { (key, value) -> current.child(key).value = value }
                    return Transaction.success(current)
                }
                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    if (error != null || !committed || snapshot?.exists() != true) failed()
                    else saved()
                }
            }, false)
        } else {
            database.child("reminders").child(reminderId).setValue(fields + ("status" to "pending"))
                .addOnSuccessListener { saved() }.addOnFailureListener { failed() }
        }
    }

    private fun saved() {
        ReminderScheduler.schedule(this)
        if (!isDestroyed) { toast("Pengingat berhasil disimpan"); finish() }
    }

    private fun failed() {
        if (!isDestroyed) {
            setSaving(false)
            toast("Gagal menyimpan atau jadwal sudah berubah. Buka kembali pengingat untuk mencoba lagi.")
        }
    }

    private fun setSaving(value: Boolean) {
        saving = value
        listOf(binding.buttonSetReminder, binding.etReminderDescription, binding.etReminderAmount, binding.reminderType,
            binding.reminderCategory, binding.reminderRepeat, binding.reminderDueDate).forEach { it.isEnabled = !value }
        binding.buttonSetReminder.text = if (value) "Menyimpan…" else "Simpan pengingat"
    }

    private fun openDatePicker() {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = TransactionFilter.dateTimestamp(binding.reminderDueDate.text.toString()) ?: System.currentTimeMillis()
        }
        DatePickerDialog(this, { _, year, month, day ->
            binding.reminderDueDate.text = String.format(Locale.ROOT, "%02d/%02d/%04d", day, month + 1, year)
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
