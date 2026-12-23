package com.yuch.aturdana.view

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.*
import android.widget.*
import androidx.navigation.fragment.findNavController
import com.yuch.aturdana.ui.MotionFragment
import com.yuch.aturdana.R
import com.yuch.aturdana.GeminiHelper

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.util.*

import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.PercentFormatter

import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.components.XAxis

class AiFragment : MotionFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        val view = inflater.inflate(R.layout.fragment_ai, container, false)

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            findNavController().popBackStack()
        }

        val btnAnalisis = view.findViewById<Button>(R.id.btnAnalisis)
        val tvHasil = view.findViewById<TextView>(R.id.tvHasil)
        val pieChart = view.findViewById<PieChart>(R.id.pieChart)
        val lineChart = view.findViewById<LineChart>(R.id.lineChart)
        val tvWarning = view.findViewById<TextView>(R.id.tvWarning)

        val progressBar = view.findViewById<ProgressBar>(R.id.progressKeuangan)
        val tvSkorBar = view.findViewById<TextView>(R.id.tvSkorBar)
        val tvSkor = view.findViewById<TextView>(R.id.tvSkor)
        val tvStatus = view.findViewById<TextView>(R.id.tvStatus)

        val supportingColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_secondary)
        pieChart.setNoDataText("Jalankan analisis untuk melihat pengeluaran per kategori.")
        lineChart.setNoDataText("Jalankan analisis untuk melihat tren bulanan.")
        pieChart.setNoDataTextColor(supportingColor)
        lineChart.setNoDataTextColor(supportingColor)
        tvHasil.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        btnAnalisis.setOnClickListener {

            btnAnalisis.isEnabled = false
            tvHasil.text = "Memuat transaksi dan menyiapkan analisis…"

            val userId = FirebaseAuth.getInstance().currentUser?.uid
            if (userId == null) {
                btnAnalisis.isEnabled = true
                tvHasil.text = "Masuk ke akun terlebih dahulu untuk membaca transaksi."
                return@setOnClickListener
            }

            val db = FirebaseDatabase.getInstance().reference.child("transaction")

            db.orderByChild("user_id").equalTo(userId)
                .addListenerForSingleValueEvent(object : ValueEventListener {

                    override fun onDataChange(snapshot: DataSnapshot) {

                        val categoryMap = HashMap<String, Float>()
                        val monthlyMap = HashMap<Int, Float>()

                        var totalPendapatan = 0f
                        var totalPengeluaran = 0f

                        val calendar = Calendar.getInstance()
                        val currentMonth = calendar.get(Calendar.MONTH) + 1
                        val currentYear = calendar.get(Calendar.YEAR)
                        val previousMonth = (calendar.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                        var bulanLalu = 0f

                        for (data in snapshot.children) {

                            val amount = data.child("amount").value.toString().toFloatOrNull() ?: 0f
                            val type = data.child("type").value.toString()
                            val date = data.child("date").value.toString()
                            val category = data.child("category_id").value.toString()

                            val parts = date.split("/")

                            if (type == "Pendapatan") totalPendapatan += amount
                            if (type == "Pengeluaran") totalPengeluaran += amount

                            if (type == "Pengeluaran" && parts.size == 3) {
                                val month = parts[1].toIntOrNull()
                                val year = parts[2].toIntOrNull()

                                if (month == currentMonth && year == currentYear) {
                                    categoryMap[category] = (categoryMap[category] ?: 0f) + amount
                                }
                                if (year == currentYear && month != null && month in 1..12) {
                                    monthlyMap[month] = (monthlyMap[month] ?: 0f) + amount
                                }
                                if (month == previousMonth.get(Calendar.MONTH) + 1 &&
                                    year == previousMonth.get(Calendar.YEAR)) {
                                    bulanLalu += amount
                                }
                            }
                        }

                        val totalSemua = categoryMap.values.sum()

                        // 🔥 TOP 3
                        val top3 = categoryMap.toList()
                            .sortedByDescending { it.second }
                            .take(3)

                        // 🔥 TREND
                        val bulanSekarang = monthlyMap[currentMonth] ?: 0f

                        val trend = when {
                            bulanSekarang > bulanLalu -> "📈 Naik"
                            bulanSekarang < bulanLalu -> "📉 Turun"
                            else -> "➖ Stabil"
                        }

                        // 🔥 PREDIKSI
                        val prediksi = (bulanSekarang + (bulanSekarang - bulanLalu)).coerceAtLeast(0f)

                        // 🔥 SCORING
                        val rasio =
                            if (totalPendapatan > 0) totalPengeluaran / totalPendapatan else 1f

                        val skor = when {
                            rasio < 0.5 -> 90
                            rasio < 0.8 -> 75
                            rasio < 1.0 -> 60
                            rasio < 1.2 -> 45
                            else -> 30
                        }

                        val status = when {
                            skor >= 80 -> "Aman"
                            skor >= 60 -> "Waspada"
                            else -> "Boros"
                        }

                        // 🔥 PIE
                        val entries = ArrayList<PieEntry>()
                        for ((category, total) in categoryMap) {
                            entries.add(PieEntry(total, category))
                        }

                        val dataSet = PieDataSet(entries, "")
                        dataSet.colors = listOf(
                            R.color.chart_category_1, R.color.chart_category_2, R.color.chart_category_3,
                            R.color.chart_category_4, R.color.chart_category_5
                        ).map { androidx.core.content.ContextCompat.getColor(requireContext(), it) }

                        val pieData = PieData(dataSet)
                        pieData.setValueFormatter(PercentFormatter(pieChart))

                        // 🔥 LINE
                        val entriesLine = ArrayList<Entry>()
                        for (i in 1..12) {
                            entriesLine.add(Entry(i.toFloat(), monthlyMap[i] ?: 0f))
                        }

                        val lineDataSet = LineDataSet(entriesLine, "")
                        lineDataSet.color = Color.parseColor("#4CAF50")
                        lineDataSet.setDrawValues(false)

                        val lineData = LineData(lineDataSet)

                        val months = listOf(
                            "", "Jan","Feb","Mar","Apr","Mei","Jun",
                            "Jul","Agu","Sep","Okt","Nov","Des"
                        )

                        activity?.runOnUiThread {
                            val typedValue = android.util.TypedValue()
                            val theme = context?.theme
                            theme?.resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue, true)
                            val colorOnSurface = if (typedValue.type >= android.util.TypedValue.TYPE_FIRST_COLOR_INT && typedValue.type <= android.util.TypedValue.TYPE_LAST_COLOR_INT) typedValue.data else Color.BLACK

                            theme?.resolveAttribute(com.google.android.material.R.attr.colorSurface, typedValue, true)
                            val colorSurface = if (typedValue.type >= android.util.TypedValue.TYPE_FIRST_COLOR_INT && typedValue.type <= android.util.TypedValue.TYPE_LAST_COLOR_INT) typedValue.data else Color.WHITE

                            // PROGRESS BAR
                            if (android.os.Build.VERSION.SDK_INT >= 24) progressBar.setProgress(skor, com.yuch.aturdana.ui.AppMotion.enabled(requireContext()))
                            else progressBar.progress = skor
                            tvSkorBar.text = "Skor: $skor / 100"

                            // Update Score and Status texts programmatically
                            tvSkor.text = skor.toString()
                            tvStatus.text = status
                            val statusColor = when (status) {
                                "Aman" -> R.color.analysis_safe
                                "Waspada" -> R.color.analysis_warning
                                else -> R.color.analysis_danger
                            }
                            tvStatus.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), statusColor))

                            val (warningText, warningColor, warningSurface) = when {
                                rasio >= 1 -> Triple("🚨 Pengeluaran melebihi pendapatan", R.color.analysis_feedback_danger, R.color.analysis_feedback_danger_surface)
                                rasio >= 0.8 -> Triple("⚠️ Hampir melewati batas aman", R.color.analysis_feedback_warning, R.color.analysis_feedback_warning_surface)
                                else -> Triple("✅ Keuangan aman", R.color.analysis_feedback_safe, R.color.analysis_feedback_safe_surface)
                            }
                            com.yuch.aturdana.ui.AppMotion.show(tvWarning, true)
                            tvWarning.text = warningText
                            tvWarning.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), warningColor))
                            tvWarning.backgroundTintList = android.content.res.ColorStateList.valueOf(
                                androidx.core.content.ContextCompat.getColor(requireContext(), warningSurface)
                            )

                            // PIE
                            pieChart.data = pieData
                            pieChart.setUsePercentValues(true)
                            pieChart.description.isEnabled = false
                            
                            // Style the center text and hole to match the theme
                            pieChart.centerText = formatRupiah(totalSemua)
                            pieChart.setCenterTextColor(colorOnSurface)
                            pieChart.setCenterTextSize(16f)
                            
                            // Make the hole transparent so it matches the card background
                            pieChart.setHoleColor(Color.TRANSPARENT)
                            pieChart.setTransparentCircleColor(Color.TRANSPARENT)
                            pieChart.holeRadius = 60f
                            
                            // Color the labels and percentages
                            pieChart.setEntryLabelColor(colorOnSurface)
                            pieChart.setEntryLabelTextSize(11f)
                            dataSet.setValueTextColor(Color.WHITE)
                            dataSet.setValueTextSize(11f)
                            
                            // Style the legend
                            pieChart.legend.textColor = colorOnSurface
                            pieChart.legend.textSize = 10f
                            pieChart.legend.isWordWrapEnabled = true
                            
                            pieChart.invalidate()

                            // LINE
                            lineChart.data = lineData
                            lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(months)
                            lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
                            lineChart.axisRight.isEnabled = false
                            
                            // Style grid lines and axes to look clean and modern
                            lineChart.xAxis.setDrawGridLines(false)
                            lineChart.axisLeft.setDrawGridLines(true)
                            lineChart.axisLeft.gridColor = Color.parseColor("#22808080") // soft light gray
                            
                            // Color axes and text labels to match system theme
                            lineChart.xAxis.textColor = colorOnSurface
                            lineChart.axisLeft.textColor = colorOnSurface
                            lineChart.legend.textColor = colorOnSurface
                            lineChart.legend.textSize = 10f
                            
                            // Style the line itself to look premium (using blue accent)
                            lineDataSet.color = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.chart_line)
                            lineDataSet.lineWidth = 3f
                            lineDataSet.setDrawCircles(true)
                            lineDataSet.setCircleColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.chart_line))
                            lineDataSet.circleRadius = 5f
                            lineDataSet.setDrawCircleHole(true)
                            lineDataSet.circleHoleColor = colorSurface
                            lineDataSet.circleHoleRadius = 2.5f
                            
                            // Fill area under line with soft semi-transparent gradient
                            lineDataSet.setDrawFilled(true)
                            val isNight = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK == android.content.res.Configuration.UI_MODE_NIGHT_YES
                            lineDataSet.fillColor = if (isNight) androidx.core.content.ContextCompat.getColor(requireContext(), R.color.chart_line) else Color.parseColor("#260284C7")
                            if (isNight) lineDataSet.fillAlpha = 38
                            
                            lineChart.description.isEnabled = false
                            lineChart.invalidate()

                            val top3Text = top3.joinToString("\n") {
                                "• ${it.first} (${formatRupiah(it.second)})"
                            }

                            tvHasil.text = """
📊 Skor: $skor ($status)

💰 Total pendapatan: ${formatRupiah(totalPendapatan)}
💸 Total pengeluaran: ${formatRupiah(totalPengeluaran)}

🔥 Top 3 pengeluaran bulan ini:
$top3Text

📊 Tren: $trend
🔮 Prediksi Bulan Depan: ${formatRupiah(prediksi)}

🤖 AI sedang menganalisis...
""".trimIndent()
                        }

                        // 🔥 AI FIX ERROR DI SINI
                        val prompt = """
Analisis keuangan mahasiswa:

Pendapatan: Rp$totalPendapatan
Pengeluaran: Rp$totalPengeluaran

Top kategori pengeluaran bulan ini: $top3
Tren pengeluaran dibanding bulan lalu: $trend
Prediksi pengeluaran bulan depan: Rp$prediksi

Berikan:
1. Kondisi keuangan
2. Risiko ke depan
3. Saran spesifik hemat
4. Target tabungan

Jawab dalam bahasa Indonesia secara ringkas, satu atau dua kalimat untuk setiap poin.
Gunakan daftar bernomor dengan judul singkat untuk setiap poin.
""".trimIndent()

                        GeminiHelper.getResponse(prompt) { result ->
                            activity?.runOnUiThread {
                                if (viewLifecycleOwnerLiveData.value == null) return@runOnUiThread
                                btnAnalisis.isEnabled = true
                                val currentText = tvHasil.text.toString().replace("🤖 AI sedang menganalisis...", "")
                                tvHasil.text = SpannableStringBuilder(currentText.trimEnd())
                                    .append("\n\n📌 Insight AI:\n")
                                    .append(formatAiText(result))
                            }
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        btnAnalisis.isEnabled = true
                        tvHasil.text = "Transaksi belum dapat dimuat. Periksa koneksi, lalu pilih Analisis AI untuk mencoba lagi."
                    }
                })
        }

        return view
    }

    private fun formatRupiah(amount: Float): String {
        return "Rp " + String.format("%,.0f", amount).replace(',', '.')
    }

    private fun formatAiText(text: String): CharSequence {
        val output = SpannableStringBuilder()
        val inlineStyle = Regex("\\*\\*(.+?)\\*\\*|__(.+?)__|(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)")
        text.lines().forEachIndexed { index, originalLine ->
            if (index > 0) output.append('\n')
            val heading = Regex("^\\s*#{1,6}\\s+").find(originalLine)
            val line = if (heading != null) originalLine.substring(heading.range.last + 1)
                else originalLine.replace(Regex("^(\\s*)[-*]\\s+"), "$1• ")
            val lineStart = output.length
            var position = 0
            inlineStyle.findAll(line).forEach { match ->
                output.append(line.substring(position, match.range.first))
                val start = output.length
                val value = match.groups[1]?.value ?: match.groups[2]?.value ?: match.groups[3]?.value.orEmpty()
                output.append(value)
                val style = if (match.groups[3] != null) Typeface.ITALIC else Typeface.BOLD
                output.setSpan(StyleSpan(style), start, output.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                position = match.range.last + 1
            }
            output.append(line.substring(position))
            if (heading != null && output.length > lineStart) {
                output.setSpan(StyleSpan(Typeface.BOLD), lineStart, output.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return output
    }
}
