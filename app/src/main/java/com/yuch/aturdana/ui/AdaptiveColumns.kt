package com.yuch.aturdana.ui

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup
import android.widget.LinearLayout

class AdaptiveColumns @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init { clipChildren = false; clipToPadding = false }

    override fun onFinishInflate() {
        super.onFinishInflate()
        val stacked = resources.configuration.fontScale > 1.3f || resources.configuration.screenWidthDp < 360
        orientation = if (stacked) VERTICAL else HORIZONTAL
        val gap = (12 * resources.displayMetrics.density).toInt()
        for (index in 0 until childCount) {
            getChildAt(index).layoutParams = LayoutParams(
                if (stacked) ViewGroup.LayoutParams.MATCH_PARENT else 0,
                if (stacked) ViewGroup.LayoutParams.WRAP_CONTENT else ViewGroup.LayoutParams.MATCH_PARENT, if (stacked) 0f else 1f
            ).apply {
                if (index > 0) { if (stacked) topMargin = gap else marginStart = gap }
            }
        }
    }
}
