package com.yuch.aturdana.data

import com.yuch.aturdana.data.pref.BudgetModel
import java.security.MessageDigest

internal data class BudgetPeriod(val month: Int, val year: Int) {
    init { require(month in 1..12 && year in 1..9999) }
    fun previous() = if (month == 1) BudgetPeriod(12, year - 1) else BudgetPeriod(month - 1, year)
    val label get() = "${months[month - 1]} $year"
    companion object {
        val months = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
    }
}

internal data class BudgetCopyDraft(val category: String, val amount: Double)

internal object BudgetCopy {
    fun existingCategories(budgets: List<BudgetModel>, userId: String, period: BudgetPeriod): Set<String> = budgets
        .filter { it.user_id == userId && it.month?.toIntOrNull() == period.month && it.year?.toIntOrNull() == period.year }
        .mapNotNull { it.category_id }.toSet()

    fun candidates(budgets: List<BudgetModel>, userId: String, target: BudgetPeriod): List<BudgetCopyDraft> {
        val previous = target.previous()
        val existing = existingCategories(budgets, userId, target)
        return budgets.filter {
            it.user_id == userId && it.month?.toIntOrNull() == previous.month && it.year?.toIntOrNull() == previous.year &&
                !it.category_id.isNullOrBlank() && it.category_id !in existing && it.amountAsDouble.isFinite() && it.amountAsDouble > 0
        }.distinctBy { it.category_id }.map { BudgetCopyDraft(requireNotNull(it.category_id), it.amountAsDouble) }.sortedBy { it.category }
    }

    fun updates(drafts: List<BudgetCopyDraft>, userId: String, target: BudgetPeriod): Map<String, Any> {
        require(drafts.isNotEmpty() && drafts.map { it.category }.distinct().size == drafts.size)
        return drafts.associate { draft ->
            require(draft.category.isNotBlank() && draft.amount.isFinite() && draft.amount > 0)
            val identity = "$userId\u0000${target.year}\u0000${target.month}\u0000${draft.category}"
            val hash = MessageDigest.getInstance("SHA-256").digest(identity.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            "budgets/copy_$hash" to mapOf("user_id" to userId, "category_id" to draft.category,
                "amount" to draft.amount.toString(), "month" to target.month.toString(), "year" to target.year.toString())
        }
    }
}
