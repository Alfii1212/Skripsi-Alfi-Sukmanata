package com.yuch.aturdana.guide

import com.yuch.aturdana.data.BudgetCopy
import com.yuch.aturdana.data.BudgetCopyDraft
import com.yuch.aturdana.data.BudgetPeriod
import com.yuch.aturdana.data.RecurringSchedule
import com.yuch.aturdana.data.TransactionEditor
import com.yuch.aturdana.data.TransactionFilter
import com.yuch.aturdana.data.pref.BudgetModel
import com.yuch.aturdana.data.pref.TransactionModel

internal enum class PracticeLesson { RECORD, EDIT, SCAN, FILTER, BUDGET, RECURRING }
internal enum class PracticeStage { START, REVIEW, SCHEDULED, COMPLETE }
internal enum class PracticeField { AMOUNT, TYPE, CATEGORY, NOTE, QUERY, MINIMUM, MAXIMUM, SOURCE, REPEAT, TRANSPORT }
internal enum class PracticeProblem(val field: PracticeField?) {
    AMOUNT(PracticeField.AMOUNT), TYPE(PracticeField.TYPE), CATEGORY(PracticeField.CATEGORY),
    NOTE(PracticeField.NOTE), REVIEW(null), QUERY(PracticeField.QUERY), SOURCE(PracticeField.SOURCE),
    RANGE(PracticeField.MAXIMUM), TRANSPORT(PracticeField.TRANSPORT), REPEAT(PracticeField.REPEAT), CONFIRM(null)
}

internal data class PracticeInput(
    val amount: Double? = null,
    val type: String = "",
    val category: String = "",
    val note: String = "",
    val query: String = "",
    val minimum: Double? = null,
    val maximum: Double? = null,
    val source: String = "",
    val repeat: String = "",
    val transport: Double? = null,
    val reviewed: Boolean = false
)

/** An offline exercise. No account, database, scanner, or notification service is accessed here. */
internal class PracticeSession(
    val lesson: PracticeLesson,
    var stage: PracticeStage = PracticeStage.START,
    var input: PracticeInput = initialInput(lesson)
) {
    var filterApplied = false

    fun act(): PracticeProblem? {
        if (stage == PracticeStage.COMPLETE) return null
        if (lesson == PracticeLesson.SCAN && stage == PracticeStage.START) {
            input = PracticeInput(amount = 32000.0, type = "Pengeluaran", category = "Makan", note = "Warung Contoh • Nasi Rp25.000 + es teh Rp7.000")
            stage = PracticeStage.REVIEW
            return null
        }
        if (lesson == PracticeLesson.BUDGET && stage == PracticeStage.START) {
            val drafts = BudgetCopy.candidates(sourceBudgets, "practice", BudgetPeriod(12, 2026))
            input = input.copy(amount = drafts.first { it.category == "Makan" }.amount,
                transport = drafts.first { it.category == "Transportasi" }.amount)
            stage = PracticeStage.REVIEW
            return null
        }
        if (lesson == PracticeLesson.RECURRING && stage == PracticeStage.SCHEDULED) return PracticeProblem.CONFIRM
        val issue = when (lesson) {
            PracticeLesson.RECORD -> transactionIssue(25000.0) ?: if (!input.note.trim().equals("Makan siang", true)) PracticeProblem.NOTE else null
            PracticeLesson.EDIT -> transactionIssue(25000.0)
            PracticeLesson.SCAN -> transactionIssue(32000.0) ?: if (!input.reviewed) PracticeProblem.REVIEW else null
            PracticeLesson.FILTER -> {
                filterApplied = true
                when {
                    !input.query.trim().equals("internet", true) -> PracticeProblem.QUERY
                    input.category != "Internet" -> PracticeProblem.CATEGORY
                    input.source != "scan" -> PracticeProblem.SOURCE
                    input.minimum != 300000.0 || input.maximum != 400000.0 -> PracticeProblem.RANGE
                    else -> null
                }
            }
            PracticeLesson.BUDGET -> when {
                input.amount != 600000.0 -> PracticeProblem.AMOUNT
                input.transport != 200000.0 -> PracticeProblem.TRANSPORT
                else -> null
            }
            PracticeLesson.RECURRING -> when {
                input.amount != 275000.0 -> PracticeProblem.AMOUNT
                input.type != "Pengeluaran" -> PracticeProblem.TYPE
                input.category != "Internet" -> PracticeProblem.CATEGORY
                !input.note.trim().equals("Internet rumah", true) -> PracticeProblem.NOTE
                input.repeat != "monthly" -> PracticeProblem.REPEAT
                else -> null
            }
        }
        if (issue == null) stage = if (lesson == PracticeLesson.RECURRING) PracticeStage.SCHEDULED else PracticeStage.COMPLETE
        return issue
    }

    fun confirmReminder(): Boolean {
        if (lesson != PracticeLesson.RECURRING || stage != PracticeStage.SCHEDULED) return false
        stage = PracticeStage.COMPLETE
        return true
    }

    private fun transactionIssue(amount: Double) = when {
        input.amount != amount -> PracticeProblem.AMOUNT
        input.type != "Pengeluaran" -> PracticeProblem.TYPE
        input.category != "Makan" -> PracticeProblem.CATEGORY
        else -> null
    }

    val filteredTransactions: List<TransactionModel>
        get() = if (!filterApplied) searchTransactions else TransactionFilter(
            "Pengeluaran", query = input.query, category = input.category.takeUnless { it.isBlank() || it == "Semua kategori" },
            source = input.source.takeIf { it in listOf("manual", "scan") }, minimum = input.minimum, maximum = input.maximum
        ).apply(searchTransactions)

    val recordedTransactions: List<TransactionModel>
        get() {
            if (lesson == PracticeLesson.EDIT) {
                if (stage != PracticeStage.COMPLETE) return listOf(originalTransaction)
                val updated = requireNotNull(TransactionEditor.update(mapOf("user_id" to "practice", "transactionId" to "contoh-makan",
                    "amount" to "20000", "source" to "manual"), "practice", mapOf("amount" to requireNotNull(input.amount).toString())))
                return listOf(originalTransaction.copy(amount = updated["amount"].toString()))
            }
            if (stage != PracticeStage.COMPLETE || lesson !in listOf(PracticeLesson.RECORD, PracticeLesson.SCAN, PracticeLesson.RECURRING)) return emptyList()
            return listOf(TransactionModel(transactionId = "contoh-${lesson.name.lowercase()}", amount = input.amount.toString(),
                category_id = input.category, description = input.note, type = input.type, date = "14/11/2026",
                source = if (lesson == PracticeLesson.SCAN) "scan" else "manual"))
        }

    val copiedBudgets: Map<String, Any>
        get() = if (lesson == PracticeLesson.BUDGET && stage == PracticeStage.COMPLETE) BudgetCopy.updates(listOf(
            BudgetCopyDraft("Makan", requireNotNull(input.amount)), BudgetCopyDraft("Transportasi", requireNotNull(input.transport))
        ), "practice", BudgetPeriod(12, 2026)) else emptyMap()

    val nextReminderDate: String?
        get() = if (lesson == PracticeLesson.RECURRING && stage == PracticeStage.COMPLETE)
            RecurringSchedule.nextDate("14/11/2026", input.repeat, 14) else null

    companion object {
        fun initialInput(lesson: PracticeLesson) = if (lesson == PracticeLesson.EDIT)
            PracticeInput(amount = 20000.0, type = "Pengeluaran", category = "Makan", note = "Makan siang") else PracticeInput()

        val originalTransaction = TransactionModel(transactionId = "contoh-makan", amount = "20000", category_id = "Makan",
            description = "Makan siang", date = "14/11/2026", type = "Pengeluaran", source = "manual")
        val sourceBudgets = listOf(BudgetModel(category_id = "Makan", amount = "500000", month = "11", year = "2026", user_id = "practice"),
            BudgetModel(category_id = "Transportasi", amount = "200000", month = "11", year = "2026", user_id = "practice"))
        val searchTransactions = listOf(
            TransactionModel(transactionId = "internet-manual", amount = "275000", category_id = "Internet", description = "Internet rumah", source = "manual", type = "Pengeluaran", date = "14/11/2026"),
            TransactionModel(transactionId = "internet-scan", amount = "350000", category_id = "Internet", description = "Internet kantor", source = "scan", type = "Pengeluaran", date = "13/11/2026"),
            TransactionModel(transactionId = "makan-scan", amount = "25000", category_id = "Makan", description = "Makan siang", source = "scan", type = "Pengeluaran", date = "12/11/2026")
        )
    }
}
