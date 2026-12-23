package com.yuch.aturdana.data

import com.yuch.aturdana.data.pref.TransactionModel
import org.junit.Assert.*
import org.junit.Test

class TransactionFilterTest {
    private fun item(id: String, amount: String = "25000", note: String = "Makan siang", category: String = "Makan",
                     source: String? = null, date: String = "14/11/2026", type: String = "Pengeluaran") =
        TransactionModel(transactionId = id, amount = amount, description = note, category_id = category, source = source, date = date, type = type)

    @Test fun combinesSearchCategoryAmountSourceAndInclusiveDates() {
        val filter = TransactionFilter("Pengeluaran", " SIANG ", "Makan", "scan", 25000.0, 50000.0,
            TransactionFilter.dateTimestamp("14/11/2026"), TransactionFilter.dateTimestamp("15/11/2026"))
        val results = filter.apply(listOf(item("start", source = "scan"), item("end", "50000", source = "scan", date = "15/11/2026"),
            item("manual"), item("cheap", "24999", source = "scan"), item("category", category = "Lain", source = "scan"),
            item("note", note = "Sarapan", source = "scan"), item("old", source = "scan", date = "13/11/2026"),
            item("income", source = "scan", type = "Pendapatan")))
        assertEquals(listOf("end", "start"), results.map { it.transactionId })
    }

    @Test fun legacyTransactionsCountAsManualAndEmptyResultsHaveZeroTotal() {
        val items = listOf(item("legacy"), item("blank", source = ""), item("manual", source = "manual"), item("scan", source = "scan"))
        assertEquals(3, TransactionFilter("Pengeluaran", source = "manual").apply(items).size)
        assertEquals(0.0, TransactionFilter("Pengeluaran", query = "tidak ditemukan").apply(items).sumOf { it.amountAsDouble }, 0.0)
    }

    @Test fun rejectsMalformedDatesAndNonFiniteAmounts() {
        assertNull(TransactionFilter.dateTimestamp("31/02/2026"))
        assertNull(TransactionFilter.dateTimestamp("14/11/2026extra"))
        val filter = TransactionFilter("Pengeluaran", start = TransactionFilter.dateTimestamp("01/11/2026"))
        assertTrue(filter.apply(listOf(item("bad date", date = "31/11/2026"), item("bad amount", amount = "NaN"))).isEmpty())
    }
}
