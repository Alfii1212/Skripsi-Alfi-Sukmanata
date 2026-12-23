package com.yuch.aturdana.scan

import org.json.JSONObject
import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

data class ScanDraft(
    val json: String,
    val documentType: String,
    val amount: Long?,
    val date: String?,
    val time: String?,
    val note: String,
    val warnings: List<String>
) {
    val isReceipt: Boolean get() = documentType == "receipt"

    companion object {
        const val EXTRA_DRAFT = "scan_draft"

        fun fromJson(json: String): ScanDraft {
            require(json.length <= 100_000) { "Hasil scan terlalu panjang. Gunakan satu bukti transaksi." }
            val data = JSONObject(json)
            val type = data.getString("document_type")
            require(type in setOf("receipt", "bank_transfer", "ewallet")) {
                "Gambar belum dikenali sebagai struk atau bukti pembayaran. Coba foto lain."
            }
            val documentCount = data.get("document_count")
            require(documentCount is Number && documentCount.toDouble() == 1.0) {
                "Gunakan satu struk atau satu bukti transaksi dalam setiap gambar."
            }
            val status = data.getString("payment_status")
            require(status in setOf("completed", "pending", "failed", "unknown")) {
                "Status transaksi tidak dikenali. Coba scan ulang."
            }
            require(status != "pending" && status != "failed") {
                "Bukti menunjukkan transaksi tertunda atau gagal. Gunakan bukti pembayaran yang berhasil."
            }
            val currency = data.text("currency")?.uppercase(Locale.ROOT)
            require(currency == null || currency == "IDR") {
                "Bukti menggunakan mata uang $currency. Pencatatan saat ini hanya mendukung rupiah."
            }
            val amount = data.text("amount")?.let { raw ->
                val normalized = when {
                    raw.matches(Regex("[0-9]{1,3}(\\.[0-9]{3})+(,00)?")) ->
                        raw.substringBefore(',').replace(".", "")
                    raw.matches(Regex("[0-9]+,[0]{2}")) -> raw.substringBefore(',')
                    else -> raw.takeIf { it.matches(Regex("[0-9]+(\\.0+)?")) }
                }
                val value = normalized
                    ?.toBigDecimalOrNull()
                require(value != null && value > BigDecimal.ZERO && value <= BigDecimal("9999999999999")) {
                    "Nominal belum terbaca dengan benar. Scan ulang gambar yang lebih jelas."
                }
                value.longValueExact()
            }
            val date = data.text("date")?.takeIf { validDate(it) }
            val time = data.text("time")?.takeIf { it.matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]")) }
            val warnings = buildList {
                addAll(data.lines("warnings"))
                if (amount == null) add("Nominal tidak terbaca. Isi jumlah transaksi.")
                if (date == null) add("Tanggal tidak terbaca. Pilih tanggal transaksi.")
                if (time == null) add("Waktu tidak terbaca. Pilih waktu transaksi.")
                if (currency == null) add("Mata uang tidak terbaca. Pastikan nominal dalam rupiah.")
                if (status == "unknown") add("Status pembayaran tidak terbaca. Pastikan transaksi sudah berhasil.")
                if (type != "receipt") add("Pilih pendapatan atau pengeluaran sesuai arah transaksi. Periksa juga biaya admin dan transfer antar rekening sendiri.")
            }.distinct()
            val note = buildList {
                data.text("merchant")?.let { add(it) }
                data.text("sender")?.let { add("Pengirim: $it") }
                data.text("recipient")?.let { add("Penerima: $it") }
                data.text("payment_method")?.let { add("Pembayaran: $it") }
                data.text("reference")?.let { add("Referensi: $it") }
                val items = data.lines("items")
                if (items.isNotEmpty()) {
                    add("\nRincian barang:")
                    addAll(items.map { "• $it" })
                }
                addAll(data.lines("adjustments"))
            }.joinToString("\n")
            return ScanDraft(json, type, amount, date, time, note, warnings)
        }

        private fun validDate(value: String): Boolean {
            if (!value.matches(Regex("[0-9]{2}/[0-9]{2}/[0-9]{4}"))) return false
            val position = ParsePosition(0)
            val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply { isLenient = false }
            return formatter.parse(value, position) != null && position.index == value.length
        }

        private fun JSONObject.text(key: String): String? {
            if (isNull(key)) return null
            val value = get(key)
            require(value is String) { "Format hasil scan tidak sesuai. Coba scan ulang." }
            return value.trim().takeIf { it.isNotEmpty() }?.also {
                require(it.length <= 2_000) { "Teks hasil scan terlalu panjang. Coba foto lain." }
            }
        }

        private fun JSONObject.lines(key: String): List<String> {
            val values = getJSONArray(key)
            require(values.length() <= 200) { "Rincian terlalu panjang. Gunakan satu bukti transaksi." }
            return (0 until values.length()).map { index ->
                val value = values.get(index)
                require(value is String && value.length <= 2_000) { "Format rincian scan tidak sesuai." }
                value.trim()
            }.filter { it.isNotEmpty() }
        }
    }
}
