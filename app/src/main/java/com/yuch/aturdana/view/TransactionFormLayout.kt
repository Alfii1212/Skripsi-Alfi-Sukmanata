package com.yuch.aturdana.view

import android.view.ViewGroup
import android.widget.LinearLayout
import com.yuch.aturdana.databinding.ActivityAddBinding

internal fun configureTransactionForm(binding: ActivityAddBinding) {
    binding.datepickerTanggal.showSoftInputOnFocus = false
    binding.timepickerWaktu.showSoftInputOnFocus = false
    val configuration = binding.root.resources.configuration
    if (configuration.fontScale <= 1.3f && configuration.screenWidthDp >= 360) return

    val rows = listOf(
        binding.typeSelector,
        binding.textInputLayoutKategori.parent as LinearLayout,
        binding.textInputLayoutTanggal.parent as LinearLayout
    )
    val gap = (8 * binding.root.resources.displayMetrics.density).toInt()
    rows.forEach { row ->
        row.orientation = LinearLayout.VERTICAL
        for (index in 0 until row.childCount) {
            row.getChildAt(index).layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { if (index > 0) topMargin = gap }
        }
    }
}
