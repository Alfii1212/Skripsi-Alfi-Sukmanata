package com.yuch.aturdana.view

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.yuch.aturdana.R
import com.yuch.aturdana.data.TransactionAdapter
import com.yuch.aturdana.data.TransactionFilter
import com.yuch.aturdana.data.pref.TransactionModel
import com.yuch.aturdana.databinding.ActivityCariTransaksiBinding
import com.yuch.aturdana.databinding.DialogTransactionFilterBinding
import com.yuch.aturdana.ui.MotionActivity
import com.yuch.aturdana.ui.MotionDialogBuilder
import java.text.SimpleDateFormat
import java.util.*

class CariTransaksiActivity : MotionActivity() {
    private lateinit var binding: ActivityCariTransaksiBinding
    private lateinit var filter: TransactionFilter
    private val adapter = TransactionAdapter(emptyList())
    private var transactions = emptyList<TransactionModel>()
    private var query: Query? = null
    private var listener: ValueEventListener? = null
    private var loaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCariTransaksiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val type = if (intent.getBooleanExtra("IS_INCOME", false)) "Pendapatan" else "Pengeluaran"
        val month = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val start = month.timeInMillis
        month.set(Calendar.DAY_OF_MONTH, month.getActualMaximum(Calendar.DAY_OF_MONTH))
        filter = TransactionFilter(type, start = start, end = month.timeInMillis)
        savedInstanceState?.let { state ->
            filter = filter.copy(query = state.getString("query").orEmpty(), category = state.getString("category"),
                source = state.getString("source"), minimum = state.getString("minimum")?.toDoubleOrNull(),
                maximum = state.getString("maximum")?.toDoubleOrNull(),
                start = state.getString("start")?.toLongOrNull(), end = state.getString("end")?.toLongOrNull())
        }
        binding.btnBack.setOnClickListener { finish() }
        binding.rvTransaksi.layoutManager = LinearLayoutManager(this)
        binding.rvTransaksi.adapter = adapter
        binding.searchNotes.setText(filter.query)
        binding.searchNotes.doAfterTextChanged {
            filter = filter.copy(query = it.toString())
            if (loaded) render()
        }
        binding.cvDateFilter.setOnClickListener { showDateRangePicker() }
        binding.buttonAdvancedFilter.setOnClickListener { showFilters() }
        binding.tvFilterAll.setOnClickListener {
            filter = TransactionFilter(type)
            binding.searchNotes.text?.clear()
            render()
        }
        (supportFragmentManager.findFragmentByTag("date_range_picker") as? MaterialDatePicker<androidx.core.util.Pair<Long, Long>>)
            ?.let(::bindDatePicker)
        updateLabels()
    }

    override fun onStart() {
        super.onStart()
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        query = FirebaseDatabase.getInstance().reference.child("transaction").orderByChild("user_id").equalTo(userId)
        binding.tvNoTransaction.text = "Memuat transaksi…"
        binding.tvNoTransaction.visibility = View.VISIBLE
        listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isDestroyed) return
                transactions = snapshot.children.mapNotNull { data ->
                    data.getValue(TransactionModel::class.java)?.apply { transactionId = data.key }
                }
                loaded = true
                render()
            }
            override fun onCancelled(error: DatabaseError) {
                loaded = false
                adapter.submitList(emptyList())
                binding.tvTotalTransaction.setFormattedCurrency(0.0)
                binding.tvNoTransaction.text = "Transaksi gagal dimuat. Ketuk untuk mencoba lagi."
                binding.tvNoTransaction.visibility = View.VISIBLE
                binding.tvNoTransaction.setOnClickListener { recreate() }
            }
        }
        query?.addValueEventListener(listener!!)
    }

    override fun onStop() {
        listener?.let { query?.removeEventListener(it) }
        listener = null
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        listOf("query" to filter.query, "category" to filter.category, "source" to filter.source,
            "minimum" to filter.minimum?.toString(), "maximum" to filter.maximum?.toString(),
            "start" to filter.start?.toString(), "end" to filter.end?.toString()).forEach { (key, value) -> outState.putString(key, value) }
        super.onSaveInstanceState(outState)
    }

    private fun render() {
        val result = filter.apply(transactions)
        adapter.submitList(result)
        binding.tvNoTransaction.text = "Tidak ada transaksi yang cocok. Ubah pencarian atau reset filter."
        binding.tvNoTransaction.setOnClickListener(null)
        binding.tvNoTransaction.visibility = if (result.isEmpty()) View.VISIBLE else View.GONE
        binding.tvTotalTransaction.setFormattedCurrency(result.sumOf { it.amountAsDouble })
        binding.tvTotalTransactionTitle.text = "Total ${filter.type.lowercase(Locale("id", "ID"))} (${result.size} transaksi)"
        updateLabels()
    }

    private fun updateLabels() {
        binding.tvDate.text = if (filter.start == null || filter.end == null) "Semua tanggal"
            else "${formatDate(filter.start!!)} – ${formatDate(filter.end!!)}"
        val count = listOf(filter.category, filter.source, filter.minimum, filter.maximum).count { it != null }
        binding.buttonAdvancedFilter.text = if (count == 0) "Filter lanjutan" else "Filter lanjutan ($count)"
    }

    private fun showFilters() {
        val form = DialogTransactionFilterBinding.inflate(layoutInflater)
        val categories = listOf("Semua kategori") + transactions.filter { it.type == filter.type }
            .mapNotNull { it.category_id?.takeIf(String::isNotBlank) }.distinct().sorted()
        form.filterCategory.setAdapter(ArrayAdapter(this, R.layout.item_dropdown_category, categories))
        form.filterCategory.setText(filter.category ?: categories.first(), false)
        val sources = linkedMapOf("Semua sumber" to null, "Manual" to "manual", "Scan" to "scan")
        form.filterSource.setAdapter(ArrayAdapter(this, R.layout.item_dropdown_category, sources.keys.toList()))
        form.filterSource.setText(sources.entries.first { it.value == filter.source }.key, false)
        filter.minimum?.let { form.filterMinimum.setMoneyValue(it) }
        filter.maximum?.let { form.filterMaximum.setMoneyValue(it) }
        val dialog = MotionDialogBuilder(this).setTitle("Filter transaksi").setView(form.root)
            .setPositiveButton("Terapkan", null).setNegativeButton("Batal", null)
            .setNeutralButton("Reset", null).create()
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                form.filterCategory.setText(categories.first(), false)
                form.filterSource.setText("Semua sumber", false)
                form.filterMinimum.text?.clear()
                form.filterMaximum.text?.clear()
            }
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val minimum = if (form.filterMinimum.text.isNullOrBlank()) null else form.filterMinimum.getCleanDoubleValue().toDouble()
                val maximum = if (form.filterMaximum.text.isNullOrBlank()) null else form.filterMaximum.getCleanDoubleValue().toDouble()
                if (minimum?.isFinite() == false || maximum?.isFinite() == false || (minimum != null && maximum != null && minimum > maximum)) {
                    form.filterMaximum.error = "Maksimum harus lebih besar atau sama dengan minimum"
                    return@setOnClickListener
                }
                filter = filter.copy(category = form.filterCategory.text.toString().takeUnless { it == categories.first() },
                    source = sources[form.filterSource.text.toString()], minimum = minimum, maximum = maximum)
                render()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showDateRangePicker() {
        if (supportFragmentManager.findFragmentByTag("date_range_picker") != null) return
        val picker = MaterialDatePicker.Builder.dateRangePicker().setTitleText("Pilih rentang tanggal").apply {
            if (filter.start != null && filter.end != null) setSelection(androidx.core.util.Pair(filter.start, filter.end))
        }.build()
        bindDatePicker(picker)
        picker.show(supportFragmentManager, "date_range_picker")
    }

    private fun bindDatePicker(picker: MaterialDatePicker<androidx.core.util.Pair<Long, Long>>) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener {
            filter = filter.copy(start = it.first, end = it.second)
            render()
        }
    }

    private fun formatDate(value: Long) = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(value))
}
