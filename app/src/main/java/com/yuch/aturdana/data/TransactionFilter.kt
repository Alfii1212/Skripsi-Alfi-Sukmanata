package com.yuch.aturdana.data

import com.yuch.aturdana.data.pref.TransactionModel
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal data class TransactionFilter(
    val type: String,
    val query: String = "",
    val category: String? = null,
    val source: String? = null,
    val minimum: Double? = null,
    val maximum: Double? = null,
    val start: Long? = null,
    val end: Long? = null
) {
    fun apply(transactions: List<TransactionModel>): List<TransactionModel> = transactions.filter { item ->
        val amount = item.amount?.toDoubleOrNull()
        val date = dateTimestamp(item.date.orEmpty())
        item.type == type && amount != null && amount.isFinite() &&
            item.description.orEmpty().contains(query.trim(), ignoreCase = true) &&
            (category == null || item.category_id == category) &&
            (source == null || (item.source?.takeIf { it.isNotBlank() } ?: "manual") == source) &&
            (minimum == null || amount >= minimum) && (maximum == null || amount <= maximum) &&
            (start == null || (date != null && date >= start)) &&
            (end == null || (date != null && date <= end))
    }.sortedWith(compareByDescending<TransactionModel> { dateTimestamp(it.date.orEmpty()) ?: Long.MIN_VALUE }
        .thenByDescending { it.time })

    companion object {
        fun dateTimestamp(value: String): Long? {
            if (!value.matches(Regex("[0-9]{2}/[0-9]{2}/[0-9]{4}"))) return null
            val position = ParsePosition(0)
            val date = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(value, position)
            return date?.time?.takeIf { position.index == value.length }
        }
    }
}
