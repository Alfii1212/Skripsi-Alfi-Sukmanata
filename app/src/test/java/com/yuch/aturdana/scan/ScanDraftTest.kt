package com.yuch.aturdana.scan

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ScanDraftTest {
    private fun receipt(): JSONObject = JSONObject().apply {
        put("document_type", "receipt")
        put("document_count", 1)
        put("payment_status", "completed")
        put("currency", "IDR")
        put("amount", "43000")
        put("date", "07/11/2026")
        put("time", "13:45")
        put("merchant", "Warung Makan")
        put("sender", JSONObject.NULL)
        put("recipient", JSONObject.NULL)
        put("payment_method", "Tunai")
        put("reference", JSONObject.NULL)
        put("items", JSONArray(listOf("Nasi ayam x2 = Rp40.000", "Es teh x1 = Rp5.000")))
        put("adjustments", JSONArray(listOf("Diskon: Rp2.000")))
        put("warnings", JSONArray())
    }

    @Test fun receiptUsesFinalTotalAndKeepsItemDetailsInOneNote() {
        val draft = ScanDraft.fromJson(receipt().toString())
        assertTrue(draft.isReceipt)
        assertEquals(43000L, draft.amount)
        assertEquals("07/11/2026", draft.date)
        assertEquals("13:45", draft.time)
        assertTrue(draft.note.contains("Nasi ayam x2 = Rp40.000"))
        assertTrue(draft.note.contains("Es teh x1 = Rp5.000"))
        assertTrue(draft.note.contains("Diskon: Rp2.000"))
        assertFalse(draft.note.contains("null"))
        assertTrue(draft.warnings.isEmpty())
    }

    @Test fun bankTransferRequiresUserToChooseDirectionAndKeepsFeeSeparate() {
        val json = receipt().apply {
            put("document_type", "bank_transfer")
            put("amount", "102500")
            put("sender", "Dina")
            put("recipient", "Budi")
            put("items", JSONArray())
            put("adjustments", JSONArray(listOf("Transfer Rp100.000; biaya admin Rp2.500")))
        }
        val draft = ScanDraft.fromJson(json.toString())
        assertFalse(draft.isReceipt)
        assertEquals(102500L, draft.amount)
        assertTrue(draft.note.contains("Pengirim: Dina"))
        assertTrue(draft.note.contains("Penerima: Budi"))
        assertTrue(draft.warnings.any { it.contains("arah transaksi") })
    }

    @Test fun ewalletIsAcceptedWithoutInventingDirection() {
        val draft = ScanDraft.fromJson(receipt().put("document_type", "ewallet").toString())
        assertFalse(draft.isReceipt)
        assertEquals("ewallet", draft.documentType)
    }

    @Test fun missingValuesStayEmptyAndRequireReview() {
        val json = receipt().apply {
            for (field in listOf("amount", "date", "time", "currency")) put(field, JSONObject.NULL)
            put("payment_status", "unknown")
        }
        val draft = ScanDraft.fromJson(json.toString())
        assertNull(draft.amount)
        assertNull(draft.date)
        assertNull(draft.time)
        assertEquals(5, draft.warnings.size)
    }

    @Test fun impossibleDateAndTimeAreNotCopiedToTransaction() {
        val draft = ScanDraft.fromJson(receipt().put("date", "31/02/2026").put("time", "24:60").toString())
        assertNull(draft.date)
        assertNull(draft.time)
        assertEquals(2, draft.warnings.size)
    }

    @Test fun leapDayIsValidatedStrictly() {
        assertEquals("29/02/2024", ScanDraft.fromJson(receipt().put("date", "29/02/2024").toString()).date)
        assertNull(ScanDraft.fromJson(receipt().put("date", "29/02/2025").toString()).date)
    }

    @Test fun multipleTransactionsAreRejected() {
        for (count in listOf(0, 2, 1.5, "1")) {
            assertThrows(IllegalArgumentException::class.java) {
                ScanDraft.fromJson(receipt().put("document_count", count).toString())
            }
        }
    }

    @Test fun unrelatedImageIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            ScanDraft.fromJson(receipt().put("document_type", "unsupported").toString())
        }
    }

    @Test fun failedAndPendingPaymentsAreRejected() {
        for (status in listOf("pending", "failed")) {
            assertThrows(IllegalArgumentException::class.java) {
                ScanDraft.fromJson(receipt().put("payment_status", status).toString())
            }
        }
    }

    @Test fun foreignCurrencyIsNotSilentlyRecordedAsRupiah() {
        assertThrows(IllegalArgumentException::class.java) {
            ScanDraft.fromJson(receipt().put("currency", "USD").put("amount", "20").toString())
        }
    }

    @Test fun formattedZeroNegativeFractionalAndOverflowAmountsAreRejected() {
        for (value in listOf("Rp43.000", "0", "-100", "43000.50", "100000000000000000000000000000", "NaN")) {
            assertThrows("Expected rejection for $value", IllegalArgumentException::class.java) {
                ScanDraft.fromJson(receipt().put("amount", value).toString())
            }
        }
    }

    @Test fun wholeRupiahWithDecimalZerosDoesNotMultiplyByHundred() {
        assertEquals(43000L, ScanDraft.fromJson(receipt().put("amount", "43000.00").toString()).amount)
    }

    @Test fun indonesianThousandsSeparatorsPreserveRupiahAmount() {
        for ((raw, expected) in listOf("38.000" to 38000L, "38.000,00" to 38000L,
            "1.234.567" to 1234567L, "38000,00" to 38000L, "38" to 38L)) {
            assertEquals(raw, expected, ScanDraft.fromJson(receipt().put("amount", raw).toString()).amount)
        }
    }

    @Test fun fractionalAndMalformedIndonesianAmountsAreRejected() {
        for (raw in listOf("38.000,50", "38,50", "38.00,00", "1.23.000")) {
            assertThrows(raw, IllegalArgumentException::class.java) {
                ScanDraft.fromJson(receipt().put("amount", raw).toString())
            }
        }
    }

    @Test fun numericJsonAmountIsRejectedInsteadOfBeingCoerced() {
        assertThrows(IllegalArgumentException::class.java) {
            ScanDraft.fromJson(receipt().put("amount", 43000).toString())
        }
    }

    @Test fun excessivelyLongNotesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            ScanDraft.fromJson(receipt().put("items", JSONArray(listOf("a".repeat(2001)))).toString())
        }
    }
}
