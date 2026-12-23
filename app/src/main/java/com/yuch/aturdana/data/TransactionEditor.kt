package com.yuch.aturdana.data

internal object TransactionEditor {
    fun update(existing: Map<*, *>, userId: String, changes: Map<String, Any>): Map<String, Any?>? {
        if (existing["user_id"] != userId) return null
        val editable = setOf("amount", "category_id", "date", "description", "time", "type")
        return existing.entries.associate { it.key.toString() to it.value } + changes.filterKeys { it in editable }
    }
}
