package com.yuch.aturdana.data

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import com.yuch.aturdana.ui.AppMotion
import com.yuch.aturdana.R
import com.yuch.aturdana.data.pref.BudgetStatusModel
import com.yuch.aturdana.view.setFormattedCurrency

class BudgetAdapter(
    budgetStatusList: List<BudgetStatusModel>,
    private val onDeleteClick: (BudgetStatusModel) -> Unit
) : ListAdapter<BudgetStatusModel, BudgetAdapter.BudgetStatusViewHolder>(DIFF) {

    init { submitList(budgetStatusList) }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<BudgetStatusModel>() {
            override fun areItemsTheSame(old: BudgetStatusModel, new: BudgetStatusModel) = old.categoryId == new.categoryId && old.month == new.month && old.year == new.year
            override fun areContentsTheSame(old: BudgetStatusModel, new: BudgetStatusModel) = old == new
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BudgetStatusViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_budget, parent, false)
        return BudgetStatusViewHolder(view)
    }

    override fun onBindViewHolder(holder: BudgetStatusViewHolder, position: Int) {
        val budgetStatus = getItem(position)
        AppMotion.bindItem(holder.itemView)
        holder.bind(budgetStatus)
    }


    inner class BudgetStatusViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val categoryTextView: TextView = itemView.findViewById(R.id.textViewCategory)
        private val budgetAmountView = itemView.findViewById<TextView>(R.id.textViewBudget)
        private val usedTextView: TextView = itemView.findViewById(R.id.textViewUsed)
        private val tvInfoRemainingOrOver: TextView = itemView.findViewById(R.id.tvInfoRemainingOrOver)
        private val remainingTextView: TextView = itemView.findViewById(R.id.textViewRemaining)
        private val dateTextView: TextView = itemView.findViewById(R.id.textViewDate)
        private val deleteButton: Button = itemView.findViewById(R.id.ibDelete)

        fun bind(budgetStatus: BudgetStatusModel) {
            val months = arrayOf(
                "", "Januari", "Februari", "Maret", "April", "Mei", "Juni",
                "Juli", "Agustus", "September", "Oktober", "November", "Desember"
            )

            val monthName = budgetStatus.month.toIntOrNull()?.let { months.getOrNull(it) }
            val year = budgetStatus.year
            val formattedDate = "$monthName $year"

            dateTextView.text = formattedDate

            categoryTextView.text = budgetStatus.categoryId
            val budgetAmount = budgetStatus.budgetAmount
            budgetAmountView.setFormattedCurrency(budgetAmount)
            val totalExpenses = budgetStatus.totalExpenses
            usedTextView.setFormattedCurrency(totalExpenses)

            val overBudgetAmount = budgetStatus.overBudgetAmount
            val remainingBudget = budgetStatus.remainingBudget
            if (budgetStatus.isOverBudget) {
                tvInfoRemainingOrOver.text = "Melebihi anggaran"
                remainingTextView.setFormattedCurrency(overBudgetAmount)
                tvInfoRemainingOrOver.setTextColor(ContextCompat.getColor(itemView.context, R.color.red))
                remainingTextView.setTextColor(ContextCompat.getColor(itemView.context, R.color.red))
            } else {
                tvInfoRemainingOrOver.text = "Sisa anggaran"
                remainingTextView.setFormattedCurrency(remainingBudget)
                tvInfoRemainingOrOver.setTextColor(ContextCompat.getColor(itemView.context, R.color.green))
                remainingTextView.setTextColor(ContextCompat.getColor(itemView.context, R.color.green))
            }

            val progress = itemView.findViewById<com.google.android.material.progressindicator.LinearProgressIndicator>(R.id.budgetProgress)
            val percent = if (budgetAmount > 0) ((totalExpenses / budgetAmount) * 100).coerceIn(0.0, 100.0).toInt() else 0
            progress.setProgressCompat(percent, AppMotion.enabled(itemView.context))
            progress.setIndicatorColor(ContextCompat.getColor(itemView.context,
                if (budgetStatus.isOverBudget) R.color.negative_text else R.color.positive))
            progress.contentDescription = "Terpakai ${percent}% dari anggaran"
            deleteButton.setOnClickListener {
                onDeleteClick(budgetStatus)
            }
        }
    }
}
