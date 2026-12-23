package com.yuch.aturdana.ui

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.annotation.IdRes
import androidx.core.view.doOnLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.yuch.aturdana.R

internal class TabFocusMotion(
    private val navigation: BottomNavigationView,
    private val indicator: View
) {
    private var selectedId = navigation.selectedItemId
    private var positioned = false
    private val bounds = Rect()
    private val easing = AnimationUtils.loadInterpolator(navigation.context, R.interpolator.motion_in_out)
    private val layoutListener = View.OnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
        if (left != oldLeft || top != oldTop || right != oldRight || bottom != oldBottom) position(animate = false)
    }

    init {
        navigation.isItemActiveIndicatorEnabled = false
        navigation.addOnLayoutChangeListener(layoutListener)
        align()
    }

    fun select(@IdRes destinationId: Int) {
        if (selectedId == destinationId && positioned) return
        selectedId = destinationId
        navigation.doOnLayout { position(animate = true) }
    }

    fun align() {
        navigation.doOnLayout { position(animate = false) }
    }

    fun dispose() {
        navigation.removeOnLayoutChangeListener(layoutListener)
        indicator.animate().cancel()
    }

    private fun position(animate: Boolean) {
        val item = navigation.findViewById<View>(selectedId) ?: return
        val container = indicator.parent as ViewGroup
        if (item.width == 0 || indicator.width == 0 || indicator.height == 0) return
        item.getDrawingRect(bounds)
        container.offsetDescendantRectToMyCoords(item, bounds)
        val horizontalInset = navigation.resources.getDimensionPixelSize(R.dimen.space_1)
        val x = bounds.exactCenterX() - indicator.left - indicator.width / 2f
        val y = bounds.top + navigation.itemPaddingTop + navigation.itemIconSize / 2f - indicator.top - indicator.height / 2f
        val scaleX = (bounds.width() - horizontalInset * 2).coerceIn(1, indicator.width).toFloat() / indicator.width

        indicator.animate().cancel()
        indicator.visibility = View.VISIBLE
        if (animate && positioned && AppMotion.enabled(navigation.context)) {
            indicator.animate().translationX(x).translationY(y).scaleX(scaleX)
                .setStartDelay(0).setDuration(AppMotion.ENTER).setInterpolator(easing).start()
        } else {
            indicator.translationX = x
            indicator.translationY = y
            indicator.scaleX = scaleX
            indicator.scaleY = 1f
        }
        positioned = true
    }
}
