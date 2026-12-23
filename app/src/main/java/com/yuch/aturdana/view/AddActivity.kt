package com.yuch.aturdana.view

import com.yuch.aturdana.ui.MotionDialogBuilder
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.TimeZone
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import com.yuch.aturdana.ui.MotionActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.yuch.aturdana.data.pref.TransactionModel
import com.yuch.aturdana.data.TransactionEditor
import com.yuch.aturdana.R
import com.yuch.aturdana.databinding.ActivityAddBinding
import com.yuch.aturdana.scan.ScanDraft
import com.yuch.aturdana.view.main.MainActivity
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddActivity : MotionActivity() {
    private lateinit var binding: ActivityAddBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    private val calendar: Calendar = Calendar.getInstance()
    private var selectedType = "Pendapatan"
    private companion object {
        const val DATE_PICKER_TAG = "transaction_date_picker"
        const val TIME_PICKER_TAG = "transaction_time_picker"
    }

    private var scanDraft: ScanDraft? = null
    private val editing get() = intent.hasExtra("EDIT_TRANSACTION_ID")
    private var loaded = false
    private var saving = false
    private lateinit var transactionId: String

    private val scanReceipt = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra(ScanDraft.EXTRA_DRAFT)?.let { json ->
                try {
                    applyScanDraft(ScanDraft.fromJson(json))
                } catch (exception: Exception) {
                    Toast.makeText(this, "Hasil scan tidak valid. Coba scan ulang.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddBinding.inflate(layoutInflater)
        setContentView(binding.root)
        configureTransactionForm(binding)
        binding.spinnerKategori.setDropDownBackgroundResource(R.drawable.bg_dropdown_menu)
        supportActionBar?.title = "Tambah Transaksi"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance().reference
        transactionId = intent.getStringExtra("EDIT_TRANSACTION_ID")
            ?: savedInstanceState?.getString("transaction_id")
            ?: requireNotNull(database.child("transaction").push().key)
        selectedType = savedInstanceState?.getString("transaction_type") ?: "Pendapatan"
        savedInstanceState?.getString(ScanDraft.EXTRA_DRAFT)?.let { scanDraft = ScanDraft.fromJson(it) }
        if (savedInstanceState == null) {
            setCurrentDateTime()
        } else {
            calendar.timeInMillis = savedInstanceState.getLong("calendar", calendar.timeInMillis)
        }
        loaded = savedInstanceState?.getBoolean("loaded") ?: !editing
        if (editing) {
            binding.formTitle.text = "Edit transaksi"
            binding.buttonSimpan.text = "Simpan Perubahan"
            binding.buttonScan.visibility = View.GONE
            supportActionBar?.title = "Edit Transaksi"
            if (!loaded) loadTransaction()
        }
        showScanReview()
        updateKategori(selectedType, clearSelection = false)

        @Suppress("UNCHECKED_CAST")
        (supportFragmentManager.findFragmentByTag(DATE_PICKER_TAG) as? MaterialDatePicker<Long>)?.let(::bindDatePicker)
        (supportFragmentManager.findFragmentByTag(TIME_PICKER_TAG) as? MaterialTimePicker)?.let(::bindTimePicker)

        binding.btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.buttonPendapatan.setOnClickListener { if (!saving) updateKategori("Pendapatan") }
        binding.buttonPengeluaran.setOnClickListener { if (!saving) updateKategori("Pengeluaran") }
        binding.buttonSimpan.setOnClickListener { saveTransaction() }
        binding.datepickerTanggal.setOnClickListener { if (!saving) openDatePicker() }
        binding.timepickerWaktu.setOnClickListener { if (!saving) openTimePicker() }
        binding.buttonTambahKategori.setOnClickListener { showAddCategoryDialog() }
        binding.buttonScan.setOnClickListener { openScan() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { returnToMain() }
        })
        if (savedInstanceState == null && intent.getBooleanExtra("OPEN_SCAN", false)) openScan()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("loaded", loaded)
        outState.putString("transaction_id", transactionId)
        outState.putString("transaction_type", selectedType)
        outState.putLong("calendar", calendar.timeInMillis)
        outState.putString(ScanDraft.EXTRA_DRAFT, scanDraft?.json)
        super.onSaveInstanceState(outState)
    }

    override fun onSupportNavigateUp(): Boolean {
        returnToMain()
        return true
    }

    private fun returnToMain() {
        if (editing) { finish(); return }
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }

    private fun openScan() {
        if (editing || saving) return
        val launch = { scanReceipt.launch(Intent(this, ScanActivity::class.java)) }
        if (binding.edittextJumlah.text?.isNotBlank() == true || binding.edittextCatatan.text.isNotBlank()) {
            MotionDialogBuilder(this)
                .setTitle("Ganti data dengan hasil scan?")
                .setMessage("Hasil scan akan mengganti jumlah, jenis, kategori, tanggal, waktu, dan catatan di form ini. Jika scan dibatalkan, data tetap tersimpan di form.")
                .setPositiveButton("Lanjut scan") { _, _ -> launch() }
                .setNegativeButton("Batal", null)
                .show()
        } else {
            launch()
        }
    }

    private fun applyScanDraft(draft: ScanDraft) {
        scanDraft = draft
        updateKategori(if (draft.isReceipt) "Pengeluaran" else "")
        binding.edittextJumlah.setMoneyValue(draft.amount?.toDouble() ?: 0.0)
        if (draft.amount == null) binding.edittextJumlah.text?.clear()
        binding.edittextCatatan.setText(draft.note)
        binding.datepickerTanggal.setText(draft.date.orEmpty())
        binding.timepickerWaktu.setText(draft.time.orEmpty())
        parseDate(draft.date.orEmpty())?.let { date -> calendar.time = date }
        draft.time?.split(":")?.let {
            calendar.set(Calendar.HOUR_OF_DAY, it[0].toInt())
            calendar.set(Calendar.MINUTE, it[1].toInt())
        }
        binding.scanReview.isChecked = false
        showScanReview()
    }

    private fun showScanReview() {
        val draft = scanDraft
        com.yuch.aturdana.ui.AppMotion.show(binding.scanSummary, draft != null)
        com.yuch.aturdana.ui.AppMotion.show(binding.scanReview, draft != null)
        binding.scanSummary.text = draft?.let {
            val selectedDate = parseDate(binding.datepickerTanggal.text.toString())
            val dateOutsideCurrentMonth = selectedDate?.let { date ->
                val selected = Calendar.getInstance().apply { time = date }
                val now = Calendar.getInstance()
                selected.get(Calendar.YEAR) != now.get(Calendar.YEAR) ||
                    selected.get(Calendar.MONTH) != now.get(Calendar.MONTH)
            } == true
            (listOf(getString(R.string.scan_review_hint)) + it.warnings +
                if (dateOutsideCurrentMonth) listOf(getString(R.string.scan_other_month_hint)) else emptyList())
                .joinToString("\n\n")
        }
    }

    private fun setCurrentDateTime() {
        binding.datepickerTanggal.setText(SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(calendar.time))
        binding.timepickerWaktu.setText(SimpleDateFormat("HH:mm", Locale.ROOT).format(calendar.time))
    }

    private fun openDatePicker() {
        if (supportFragmentManager.isStateSaved || supportFragmentManager.findFragmentByTag(DATE_PICKER_TAG) != null) return
        val selectedDate = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
        }
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.transaction_choose_date)
            .setPositiveButtonText(R.string.picker_confirm)
            .setNegativeButtonText(R.string.cancel)
            .setSelection(selectedDate.timeInMillis)
            .build()
        bindDatePicker(picker)
        picker.show(supportFragmentManager, DATE_PICKER_TAG)
        supportFragmentManager.executePendingTransactions()
    }

    private fun bindDatePicker(picker: MaterialDatePicker<Long>) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener { selection ->
            val selected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = selection }
            calendar.set(selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH))
            binding.datepickerTanggal.setText(SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(calendar.time))
            if (scanDraft != null) showScanReview()
        }
    }

    private fun openTimePicker() {
        if (supportFragmentManager.isStateSaved || supportFragmentManager.findFragmentByTag(TIME_PICKER_TAG) != null) return
        val picker = MaterialTimePicker.Builder()
            .setTitleText(R.string.transaction_choose_time)
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(calendar.get(Calendar.HOUR_OF_DAY))
            .setMinute(calendar.get(Calendar.MINUTE))
            .setPositiveButtonText(R.string.picker_confirm)
            .setNegativeButtonText(R.string.cancel)
            .build()
        bindTimePicker(picker)
        picker.show(supportFragmentManager, TIME_PICKER_TAG)
        supportFragmentManager.executePendingTransactions()
    }

    private fun bindTimePicker(picker: MaterialTimePicker) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener {
            calendar.set(Calendar.HOUR_OF_DAY, picker.hour)
            calendar.set(Calendar.MINUTE, picker.minute)
            binding.timepickerWaktu.setText(SimpleDateFormat("HH:mm", Locale.ROOT).format(calendar.time))
        }
    }

    private fun updateButtonSelectionVisuals() {
        listOf(binding.buttonPendapatan to "Pendapatan", binding.buttonPengeluaran to "Pengeluaran").forEach { (button, type) ->
            val active = selectedType == type
            button.isCheckable = true
            button.isSelected = active
            button.isChecked = active
            button.strokeWidth = resources.displayMetrics.density.toInt().coerceAtLeast(1)
            button.strokeColor = ColorStateList.valueOf(ContextCompat.getColor(this, if (active) R.color.foundation_blue else R.color.input_outline))
            val background = if (active) R.color.foundation_blue else R.color.surface
            button.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, background))
            button.setTextColor(ContextCompat.getColor(this, if (active) R.color.white else R.color.inactive_color))
        }
    }

    private fun updateKategori(type: String, clearSelection: Boolean = true) {
        selectedType = type
        updateButtonSelectionVisuals()
        if (clearSelection) binding.spinnerKategori.setText("", false)
        binding.spinnerKategori.setAdapter(ArrayAdapter<String>(this, R.layout.item_dropdown_category, emptyList()))
        val userId = auth.currentUser?.uid ?: return
        if (type.isEmpty()) return
        database.child("users").child(userId).child("categories")
            .orderByChild("type").equalTo(type)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (selectedType != type || isDestroyed) return
                    val categories = snapshot.children.mapNotNull { it.child("name").getValue(String::class.java) }
                    binding.spinnerKategori.setAdapter(ArrayAdapter(this@AddActivity, R.layout.item_dropdown_category, categories))
                }
                override fun onCancelled(error: DatabaseError) {
                    if (!isDestroyed) Toast.makeText(this@AddActivity, "Kategori gagal dimuat. Pilih jenis transaksi untuk mencoba lagi.", Toast.LENGTH_LONG).show()
                }
            })
    }

    private fun showAddCategoryDialog() {
        if (selectedType.isEmpty()) {
            Toast.makeText(this, "Pilih pendapatan atau pengeluaran terlebih dahulu", Toast.LENGTH_SHORT).show()
            return
        }
        val dialogLayout = layoutInflater.inflate(R.layout.dialog_add_category, null)
        val input = dialogLayout.findViewById<EditText>(R.id.editTextCategory)
        MotionDialogBuilder(this)
            .setTitle("Tambah Kategori")
            .setView(dialogLayout)
            .setPositiveButton("Tambah") { _, _ ->
                val category = input.text.toString().trim()
                if (category.isNotEmpty()) saveCategoryToFirebase(category)
                else Toast.makeText(this, "Kategori tidak boleh kosong", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun saveCategoryToFirebase(category: String) {
        val type = selectedType
        val userId = auth.currentUser?.uid ?: return
        val reference = database.child("users").child(userId).child("categories").push()
        reference.setValue(mapOf("name" to category, "type" to type, "user_id" to userId))
            .addOnSuccessListener {
                if (!isDestroyed && selectedType == type) {
                    updateKategori(type)
                    binding.spinnerKategori.setText(category, false)
                    Toast.makeText(this, "Kategori berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { Toast.makeText(this, "Gagal menambahkan kategori", Toast.LENGTH_SHORT).show() }
    }

    private fun saveTransaction() {
        if (saving || !loaded) return
        val type = selectedType
        val category = binding.spinnerKategori.text.toString().trim()
        val amount = binding.edittextJumlah.getCleanDoubleValue().toDouble()
        val note = binding.edittextCatatan.text.toString()
        val date = binding.datepickerTanggal.text.toString()
        val time = binding.timepickerWaktu.text.toString()
        if (type.isEmpty()) {
            Toast.makeText(this, "Pilih pendapatan atau pengeluaran sesuai arah transaksi", Toast.LENGTH_LONG).show()
            return
        }
        if (category.isEmpty()) {
            binding.spinnerKategori.error = "Pilih kategori"
            return
        }
        if (!amount.isFinite() || amount <= 0) {
            binding.edittextJumlah.error = "Jumlah harus lebih dari 0"
            binding.edittextJumlah.requestFocus()
            return
        }
        val parsedDate = parseDate(date)
        if (parsedDate == null) {
            binding.datepickerTanggal.error = "Pilih tanggal transaksi"
            return
        }
        if (!time.matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]"))) {
            binding.timepickerWaktu.error = "Pilih waktu transaksi"
            return
        }
        if (scanDraft != null && !binding.scanReview.isChecked) {
            Toast.makeText(this, "Periksa hasil scan lalu centang konfirmasi sebelum menyimpan", Toast.LENGTH_LONG).show()
            binding.scanReview.requestFocus()
            return
        }
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "Silakan masuk kembali sebelum menyimpan transaksi", Toast.LENGTH_LONG).show()
            return
        }
        setSaving(true)
        val save = { saveTransactionToFirebase(userId, type, category, amount, note, date, time) }
        if (type == "Pendapatan") {
            save()
            return
        }
        val month = SimpleDateFormat("M", Locale.ROOT).format(parsedDate)
        val year = SimpleDateFormat("yyyy", Locale.ROOT).format(parsedDate)
        database.child("budgets").orderByChild("user_id").equalTo(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (isDestroyed) return
                    val budget = snapshot.children.firstOrNull {
                        it.child("category_id").getValue(String::class.java) == category &&
                            it.child("month").getValue(String::class.java) == month &&
                            it.child("year").getValue(String::class.java) == year
                    }?.child("amount")?.getValue(String::class.java)?.toDoubleOrNull() ?: 0.0
                    if (budget <= 0) { save(); return }
                    database.child("transaction").orderByChild("user_id").equalTo(userId)
                        .addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(transactions: DataSnapshot) {
                                if (isDestroyed) return
                                val totalSpent = transactions.children.filter {
                                    val transactionDate = parseDate(it.child("date").getValue(String::class.java).orEmpty())
                                    transactionDate != null &&
                                        it.child("type").getValue(String::class.java) == "Pengeluaran" &&
                                        it.child("category_id").getValue(String::class.java) == category &&
                                        SimpleDateFormat("M", Locale.ROOT).format(transactionDate) == month &&
                                        SimpleDateFormat("yyyy", Locale.ROOT).format(transactionDate) == year &&
                                        it.key != transactionId
                                }.sumOf { it.child("amount").getValue(String::class.java)?.toDoubleOrNull() ?: 0.0 }
                                if (totalSpent + amount > budget) {
                                    MotionDialogBuilder(this@AddActivity)
                                        .setTitle("Anggaran habis")
                                        .setMessage("Transaksi ini melebihi anggaran kategori pada bulan yang dipilih. Tetap simpan?")
                                        .setPositiveButton("Simpan") { _, _ -> save() }
                                        .setNegativeButton("Batal") { _, _ -> setSaving(false) }
                                        .setOnCancelListener { setSaving(false) }
                                        .show()
                                } else save()
                            }
                            override fun onCancelled(error: DatabaseError) { saveFailed() }
                        })
                }
                override fun onCancelled(error: DatabaseError) { saveFailed() }
            })
    }

    private fun saveTransactionToFirebase(userId: String, type: String, category: String, amount: Double, note: String, date: String, time: String) {
        val transaction = mutableMapOf<String, Any>(
            "type" to type, "category_id" to category, "amount" to amount.toString(),
            "description" to note, "date" to date, "time" to time, "user_id" to userId
        )
        scanDraft?.let {
            transaction["source"] = "scan"
            transaction["document_type"] = it.documentType
        }
        val reference = database.child("transaction").child(transactionId)
        if (editing) {
            reference.runTransaction(object : Transaction.Handler {
                override fun doTransaction(current: MutableData): Transaction.Result {
                    if (current.value == null) return Transaction.success(current)
                    val existing = current.value as? Map<*, *> ?: return Transaction.abort()
                    current.value = TransactionEditor.update(existing, userId, transaction) ?: return Transaction.abort()
                    return Transaction.success(current)
                }
                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    if (isDestroyed) return
                    if (error != null || !committed || snapshot?.exists() != true) {
                        saveFailed()
                    } else {
                        Toast.makeText(this@AddActivity, "Perubahan transaksi berhasil disimpan", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }, false)
            return
        }
        reference.setValue(transaction)
            .addOnSuccessListener {
                if (!isDestroyed && !isFinishing) {
                    Toast.makeText(this, "Transaksi berhasil disimpan", Toast.LENGTH_SHORT).show()
                    returnToMain()
                }
            }
            .addOnFailureListener { saveFailed() }
    }

    private fun loadTransaction() {
        setSaving(true)
        database.child("transaction").child(transactionId).get()
            .addOnSuccessListener { snapshot ->
                if (isDestroyed) return@addOnSuccessListener
                val transaction = snapshot.getValue(TransactionModel::class.java)
                if (transaction == null || snapshot.child("user_id").getValue(String::class.java) != auth.currentUser?.uid) {
                    Toast.makeText(this, "Transaksi tidak ditemukan", Toast.LENGTH_LONG).show()
                    finish()
                    return@addOnSuccessListener
                }
                updateKategori(transaction.type.orEmpty())
                binding.spinnerKategori.setText(transaction.category_id, false)
                binding.edittextJumlah.setMoneyValue(transaction.amountAsDouble)
                binding.edittextCatatan.setText(transaction.description)
                binding.datepickerTanggal.setText(transaction.date)
                binding.timepickerWaktu.setText(transaction.time)
                parseDate(transaction.date.orEmpty())?.let { calendar.time = it }
                transaction.time?.split(":")?.takeIf { it.size == 2 }?.let {
                    calendar.set(Calendar.HOUR_OF_DAY, it[0].toIntOrNull() ?: 0)
                    calendar.set(Calendar.MINUTE, it[1].toIntOrNull() ?: 0)
                }
                loaded = true
                setSaving(false)
            }
            .addOnFailureListener {
                if (!isDestroyed) {
                    Toast.makeText(this, "Transaksi gagal dimuat. Buka kembali untuk mencoba lagi.", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
    }

    private fun setSaving(value: Boolean) {
        saving = value
        binding.buttonSimpan.isEnabled = !value
        binding.buttonSimpan.text = if (value) "Menyimpan…" else if (editing) "Simpan Perubahan" else "Simpan Transaksi"
        binding.buttonScan.isEnabled = !value
        binding.buttonPendapatan.isEnabled = !value
        binding.buttonPengeluaran.isEnabled = !value
        binding.buttonTambahKategori.isEnabled = !value
        binding.spinnerKategori.isEnabled = !value
        binding.edittextJumlah.isEnabled = !value
        binding.edittextCatatan.isEnabled = !value
        binding.scanReview.isEnabled = !value
    }

    private fun saveFailed() {
        if (isDestroyed) return
        setSaving(false)
        Toast.makeText(this, "Gagal memeriksa atau menyimpan transaksi. Coba lagi.", Toast.LENGTH_LONG).show()
    }

    private fun parseDate(value: String): Date? {
        if (!value.matches(Regex("[0-9]{2}/[0-9]{2}/[0-9]{4}"))) return null
        val position = ParsePosition(0)
        val date = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply { isLenient = false }.parse(value, position)
        return date?.takeIf { position.index == value.length }
    }
}
