package com.yuch.aturdana.data.pref

data class TransactionModel(
    var transactionId: String? = "",
    val amount: String? = "",
    val category_id: String? = "",
    val date: String? = "",
    val description: String? = "",
    val time: String? = "",
    val type: String? = "",
    val userId: String? = "",
    var month: String? = "",
    var year: String? = "",
    val source: String? = null,
    val document_type: String? = null
){
    // Convenience method to get amount as Double
    val amountAsDouble: Double
        get() = amount?.toDoubleOrNull() ?: 0.0
}
