package com.yuch.aturdana.view

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.yuch.aturdana.R
import com.yuch.aturdana.data.BudgetCopy
import com.yuch.aturdana.data.BudgetCopyDraft
import com.yuch.aturdana.data.BudgetPeriod
import com.yuch.aturdana.data.pref.BudgetModel
import com.yuch.aturdana.databinding.ActivityCopyBudgetBinding
import com.yuch.aturdana.ui.MotionActivity
import java.util.Calendar

class CopyBudgetActivity : MotionActivity() {
    private lateinit var binding: ActivityCopyBudgetBinding
    private var period: BudgetPeriod? = null
    private val inputs = linkedMapOf<String, MoneyEditText>()
    private var busy = false
    private val database get() = FirebaseDatabase.getInstance().reference
    private val userId get() = FirebaseAuth.getInstance().currentUser?.uid

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCopyBudgetBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBack.setOnClickListener { finish() }
        val calendar = Calendar.getInstance()
        binding.targetMonth.adapter = ArrayAdapter(this, R.layout.item_spinner_selected, BudgetPeriod.months).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown)
        }
        binding.targetMonth.setSelection(savedInstanceState?.getInt("month") ?: calendar.get(Calendar.MONTH))
        binding.targetYear.setText(savedInstanceState?.getString("year") ?: calendar.get(Calendar.YEAR).toString())
        binding.copyStatus.text = "Anggaran yang sudah ada pada bulan tujuan akan dilewati."
        savedInstanceState?.getStringArrayList("categories")?.let { categories ->
            val amounts = savedInstanceState.getDoubleArray("amounts") ?: return@let
            val savedMonth = savedInstanceState.getInt("draft_month")
            val savedYear = savedInstanceState.getInt("draft_year")
            if (savedMonth in 1..12 && savedYear in 1900..9999 && categories.size == amounts.size) {
                period = BudgetPeriod(savedMonth, savedYear)
                render(categories.mapIndexed { index, category -> BudgetCopyDraft(category, amounts[index]) })
            }
        }
        binding.targetMonth.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = invalidateDrafts()
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        binding.targetYear.doAfterTextChanged { invalidateDrafts() }
        binding.buttonLoad.setOnClickListener { load() }
        binding.buttonSave.setOnClickListener { save() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("month", binding.targetMonth.selectedItemPosition)
        outState.putString("year", binding.targetYear.text.toString())
        period?.let {
            outState.putInt("draft_month", it.month)
            outState.putInt("draft_year", it.year)
            outState.putStringArrayList("categories", ArrayList(inputs.keys))
            outState.putDoubleArray("amounts", inputs.values.map { input -> input.getCleanDoubleValue().toDouble() }.toDoubleArray())
        }
        super.onSaveInstanceState(outState)
    }

    private fun selectedPeriod(): BudgetPeriod? {
        val year = binding.targetYear.text.toString().toIntOrNull() ?: return null
        return if (year in 1900..9999) BudgetPeriod(binding.targetMonth.selectedItemPosition + 1, year) else null
    }

    private fun invalidateDrafts() {
        if (period != null && selectedPeriod() != period) {
            period = null
            inputs.clear()
            binding.draftList.removeAllViews()
            binding.buttonSave.isEnabled = false
            binding.copyStatus.text = "Periode berubah. Muat anggaran bulan sebelumnya untuk melanjutkan."
        }
    }

    private fun load() {
        if (busy) return
        val uid = userId ?: return
        val target = selectedPeriod()
        if (target == null) { binding.targetYear.error = "Masukkan tahun antara 1900 dan 9999"; return }
        setBusy(true)
        binding.copyStatus.text = "Memuat anggaran ${target.previous().label}…"
        database.child("budgets").orderByChild("user_id").equalTo(uid).get().addOnSuccessListener { snapshot ->
            if (isDestroyed) return@addOnSuccessListener
            val budgets = snapshot.children.mapNotNull { it.getValue(BudgetModel::class.java) }
            period = target
            render(BudgetCopy.candidates(budgets, uid, target))
            setBusy(false)
        }.addOnFailureListener { failed("Anggaran gagal dimuat. Periksa koneksi dan coba lagi.") }
    }

    private fun render(drafts: List<BudgetCopyDraft>) {
        val target = period ?: return
        inputs.clear()
        binding.draftList.removeAllViews()
        binding.copyStatus.text = if (drafts.isEmpty()) {
            "Tidak ada anggaran yang dapat disalin dari ${target.previous().label}. Anggaran bulan sebelumnya mungkin kosong atau semua kategori sudah ada di ${target.label}."
        } else {
            "${drafts.size} kategori dari ${target.previous().label} untuk ${target.label}. Sesuaikan nominal sebelum menyimpan. Kategori yang sudah ada dilewati."
        }
        drafts.forEach { draft ->
            val layout = TextInputLayout(this, null, com.google.android.material.R.attr.textInputOutlinedStyle).apply {
                hint = "${draft.category} • Batas anggaran"
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = (16 * resources.displayMetrics.density).toInt()
                }
            }
            val input = MoneyEditText(layout.context).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                isSaveEnabled = false
                setMoneyValue(draft.amount)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
                minHeight = (56 * resources.displayMetrics.density).toInt()
            }
            layout.addView(input, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            binding.draftList.addView(layout)
            inputs[draft.category] = input
        }
        binding.buttonSave.isEnabled = drafts.isNotEmpty() && !busy
    }

    private fun save() {
        if (busy) return
        val uid = userId ?: return
        val target = period ?: return
        if (target != selectedPeriod() || inputs.isEmpty()) return
        val drafts = inputs.map { (category, input) -> BudgetCopyDraft(category, input.getCleanDoubleValue().toDouble()) }
        val invalid = drafts.firstOrNull { !it.amount.isFinite() || it.amount <= 0 }
        if (invalid != null) {
            inputs[invalid.category]?.apply { error = "Jumlah harus lebih dari 0"; requestFocus() }
            return
        }
        setBusy(true)
        database.child("budgets").orderByChild("user_id").equalTo(uid).get().addOnSuccessListener { snapshot ->
            if (isDestroyed) return@addOnSuccessListener
            val budgets = snapshot.children.mapNotNull { it.getValue(BudgetModel::class.java) }
            val existing = BudgetCopy.existingCategories(budgets, uid, target)
            if (drafts.any { it.category in existing }) {
                setBusy(false)
                binding.copyStatus.text = "Ada kategori yang baru ditambahkan di bulan tujuan. Muat ulang agar anggaran yang sudah ada tetap terjaga."
                binding.buttonSave.isEnabled = false
                return@addOnSuccessListener
            }
            database.updateChildren(BudgetCopy.updates(drafts, uid, target)).addOnSuccessListener {
                if (!isDestroyed) {
                    Toast.makeText(this, "${drafts.size} anggaran untuk ${target.label} berhasil disimpan", Toast.LENGTH_LONG).show()
                    finish()
                }
            }.addOnFailureListener { failed("Gagal menyimpan anggaran. Draf tetap tersedia untuk dicoba lagi.") }
        }.addOnFailureListener { failed("Gagal memeriksa anggaran bulan tujuan. Coba lagi.") }
    }

    private fun setBusy(value: Boolean) {
        busy = value
        binding.buttonLoad.isEnabled = !value
        binding.buttonSave.isEnabled = !value && inputs.isNotEmpty()
        binding.buttonSave.text = if (value) "Memproses…" else "Simpan anggaran bulan baru"
        binding.targetMonth.isEnabled = !value
        binding.targetYear.isEnabled = !value
        inputs.values.forEach { it.isEnabled = !value }
    }

    private fun failed(message: String) {
        if (!isDestroyed) { setBusy(false); binding.copyStatus.text = message }
    }
}
