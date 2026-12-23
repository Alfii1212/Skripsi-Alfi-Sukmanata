package com.yuch.aturdana.data

import org.junit.Assert.*
import org.junit.Test

class TransactionEditorTest {
    @Test fun editingScannedTransactionPreservesIdentityAndProvenance() {
        val existing = mapOf("user_id" to "owner", "transactionId" to "original", "source" to "scan",
            "document_type" to "receipt", "amount" to "15000", "date" to "01/11/2026", "description" to "Lama")
        val updated = TransactionEditor.update(existing, "owner", mapOf("amount" to "20000",
            "date" to "02/11/2026", "category_id" to "Makan", "description" to "Baru", "source" to "manual"))!!
        assertEquals("20000", updated["amount"])
        assertEquals("02/11/2026", updated["date"])
        assertEquals("Makan", updated["category_id"])
        assertEquals("Baru", updated["description"])
        assertEquals("original", updated["transactionId"])
        assertEquals("scan", updated["source"])
        assertEquals("receipt", updated["document_type"])
    }

    @Test fun cannotEditAnotherUsersTransactionOrRecreateDeletedTransaction() {
        assertNull(TransactionEditor.update(mapOf("user_id" to "other"), "owner", mapOf("amount" to "20000")))
        assertNull(TransactionEditor.update(emptyMap<String, Any>(), "owner", mapOf("amount" to "20000")))
    }
}
