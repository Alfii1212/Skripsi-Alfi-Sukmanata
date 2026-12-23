package com.yuch.aturdana.data

import com.yuch.aturdana.data.pref.ReminderModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal object RecurringSchedule {
    val repeatLabels = linkedMapOf("Sekali saja" to "none", "Mingguan" to "weekly", "Bulanan" to "monthly")

    fun nextDate(date: String, repeat: String, anchorDay: Int): String? {
        val timestamp = TransactionFilter.dateTimestamp(date) ?: return null
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = timestamp }
        when (repeat) {
            "weekly" -> calendar.add(Calendar.DAY_OF_MONTH, 7)
            "monthly" -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.add(Calendar.MONTH, 1)
                calendar.set(Calendar.DAY_OF_MONTH, anchorDay.coerceIn(1, calendar.getActualMaximum(Calendar.DAY_OF_MONTH)))
            }
            else -> return null
        }
        return SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(calendar.time)
    }

    fun occurrenceId(id: String, date: String) = "reminder_${id}_${date.replace("/", "")}"

    fun confirmationUpdates(id: String, userId: String, reminder: ReminderModel, time: String): Map<String, Any> {
        val date = requireNotNull(reminder.reminderDate)
        require(TransactionFilter.dateTimestamp(date) != null)
        val amount = reminder.reminderAmount?.toDoubleOrNull()
        require(amount != null && amount.isFinite() && amount > 0)
        val transactionId = occurrenceId(id, date)
        val type = reminder.type ?: "Pengeluaran"
        require(type in listOf("Pendapatan", "Pengeluaran"))
        val anchor = reminder.anchorDay ?: date.substring(0, 2).toInt()
        val next = nextDate(date, reminder.repeat, anchor)
        val updates = mutableMapOf<String, Any>(
            "transaction/$transactionId" to mapOf(
                "user_id" to userId, "type" to type, "amount" to reminder.reminderAmount,
                "description" to reminder.reminderDesc.orEmpty(), "category_id" to (reminder.category_id ?: "Tagihan"),
                "date" to date, "time" to time, "source" to "manual", "reminder_id" to id
            ),
            "reminders/$id/status" to if (next == null) "selesai" else "pending"
        )
        if (next != null) {
            updates["reminders/$id/reminderDate"] = next
            updates["reminders/$id/anchorDay"] = anchor
        }
        return updates
    }

    fun isDue(reminder: ReminderModel, today: String): Boolean {
        val due = TransactionFilter.dateTimestamp(reminder.reminderDate.orEmpty()) ?: return false
        val now = TransactionFilter.dateTimestamp(today) ?: return false
        return reminder.status != "selesai" && due <= now
    }

    fun today(): String = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(Date())
}
