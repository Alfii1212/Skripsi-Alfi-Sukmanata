package com.yuch.aturdana.view

import android.content.Intent
import android.content.Context
import com.yuch.aturdana.ui.AppMotion
import java.text.SimpleDateFormat
import android.os.Bundle
import android.view.View
import com.yuch.aturdana.ui.MotionFragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.yuch.aturdana.ui.AppMotion.navigationAnimation
import com.yuch.aturdana.ui.navigateToTab
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.yuch.aturdana.R
import com.yuch.aturdana.data.TransactionAdapter
import com.yuch.aturdana.data.pref.TransactionModel
import com.yuch.aturdana.databinding.FragmentHomeBinding
import java.util.Calendar
import java.util.Locale

class HomeFragment : MotionFragment(R.layout.fragment_home) {
    private var _binding: FragmentHomeBinding? = null
    private var query: Query? = null
    private var balanceHidden = false
    private var currentTransactions = emptyList<TransactionModel>()
    private var listener: ValueEventListener? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentHomeBinding.bind(view)
        _binding = binding
        binding.rvTransaksi.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTransaksi.adapter = TransactionAdapter(emptyList())
        binding.tvPeriod.text = SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(java.util.Date())
        val preferences = requireContext().getSharedPreferences("appearance", Context.MODE_PRIVATE)
        balanceHidden = preferences.getBoolean("hide_balances", false)
        binding.btnToggleBalance.setOnClickListener {
            it.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            balanceHidden = !balanceHidden
            preferences.edit().putBoolean("hide_balances", balanceHidden).apply()
            renderTotals(currentTransactions)
            updatePrivacyButton()
        }
        updatePrivacyButton()
        renderTotals(emptyList())
        binding.btnProfile.setOnClickListener { findNavController().navigateToTab(R.id.akunFragment, requireContext()) }
        binding.btnQuickAdd.setOnClickListener { startActivity(Intent(requireContext(), AddActivity::class.java)) }
        binding.btnQuickScan.setOnClickListener {
            startActivity(Intent(requireContext(), AddActivity::class.java).putExtra("OPEN_SCAN", true))
        }
        binding.cardPendapatan.setOnClickListener { openTransactions(true) }
        binding.cardPengeluaran.setOnClickListener { openTransactions(false) }
        binding.btnAi.setOnClickListener { navigateWithAnimation(R.id.aiFragment) }
        binding.tvEmptyTransactions.setOnClickListener { loadTransactions() }
        loadTransactions()
    }

    private fun navigateWithAnimation(destination: Int) {
        findNavController().navigate(destination, null, navOptions {
            navigationAnimation(requireContext())
        })
    }

    private fun openTransactions(income: Boolean) {
        startActivity(Intent(requireContext(), CariTransaksiActivity::class.java).putExtra("IS_INCOME", income))
    }

    private fun loadTransactions() {
        val binding = _binding ?: return
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        listener?.let { query?.removeEventListener(it) }
        binding.tvEmptyTransactions.apply {
            setText(R.string.home_loading)
            visibility = View.VISIBLE
            isClickable = false
            isFocusable = false
        }
        query = FirebaseDatabase.getInstance().reference.child("transaction")
            .orderByChild("user_id").equalTo(userId)
        listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val currentBinding = _binding ?: return
                val transactions = snapshot.children.mapNotNull { data ->
                    data.getValue(TransactionModel::class.java)?.apply { transactionId = data.key }
                }.sortedByDescending { transactionTime(it) }
                currentTransactions = transactions
                (currentBinding.rvTransaksi.adapter as TransactionAdapter).submitList(transactions)
                AppMotion.show(currentBinding.rvTransaksi, transactions.isNotEmpty())
                currentBinding.tvEmptyTransactions.apply {
                    setText(R.string.home_empty)
                    visibility = if (transactions.isEmpty()) View.VISIBLE else View.GONE
                    isClickable = false
                    isFocusable = false
                }
                renderTotals(transactions)
            }

            override fun onCancelled(error: DatabaseError) {
                _binding?.apply {
                    rvTransaksi.visibility = View.GONE
                    tvEmptyTransactions.apply {
                        setText(R.string.home_error)
                        visibility = View.VISIBLE
                        isClickable = true
                        isFocusable = true
                    }
                }
            }
        }
        query?.addValueEventListener(listener!!)
    }

    private fun renderTotals(transactions: List<TransactionModel>) {
        val binding = _binding ?: return
        val now = Calendar.getInstance()
        val monthly = transactions.filter {
            val date = Calendar.getInstance().apply { timeInMillis = transactionTime(it) }
            date.get(Calendar.MONTH) == now.get(Calendar.MONTH) && date.get(Calendar.YEAR) == now.get(Calendar.YEAR)
        }
        val income = monthly.filter { it.type == "Pendapatan" }
        val expenses = monthly.filter { it.type == "Pengeluaran" }
        val balance = transactions.sumOf {
            val amount = it.amount?.toDoubleOrNull() ?: 0.0
            when (it.type) { "Pendapatan" -> amount; "Pengeluaran" -> -amount; else -> 0.0 }
        }.toCurrencyFormat()
        val incomeText = income.sumOf { it.amount?.toDoubleOrNull() ?: 0.0 }.toCurrencyFormat()
        val expenseText = expenses.sumOf { it.amount?.toDoubleOrNull() ?: 0.0 }.toCurrencyFormat()
        AppMotion.text(binding.tvTotalSaldo, if (balanceHidden) "••••••" else balance)
        AppMotion.text(binding.tvTotalPendapatan, if (balanceHidden) "••••••" else incomeText)
        AppMotion.text(binding.tvTotalPengeluaran, if (balanceHidden) "••••••" else expenseText)
        binding.tvTerakhirUpdatePendapatan.text = income.firstOrNull()?.let {
            getString(R.string.home_updated, "${it.date} · ${it.time.orEmpty()}")
        } ?: getString(R.string.home_no_pendapatan)
        binding.tvTerakhirUpdatePengeluaran.text = expenses.firstOrNull()?.let {
            getString(R.string.home_updated, "${it.date} · ${it.time.orEmpty()}")
        } ?: getString(R.string.home_no_pengeluaran)
    }

    private fun updatePrivacyButton() {
        _binding?.btnToggleBalance?.apply {
            setImageResource(if (balanceHidden) R.drawable.ic_eye_off else R.drawable.ic_eye)
            contentDescription = if (balanceHidden) "Tampilkan nominal" else "Sembunyikan nominal"
            isSelected = balanceHidden
        }
    }

    private fun transactionTime(transaction: TransactionModel): Long = try {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).apply { isLenient = false }
            .parse("${transaction.date} ${transaction.time ?: "00:00"}")?.time ?: 0L
    } catch (_: java.text.ParseException) { 0L }

    override fun onDestroyView() {
        listener?.let { query?.removeEventListener(it) }
        listener = null
        query = null
        _binding = null
        super.onDestroyView()
    }
}
