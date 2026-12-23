package com.yuch.aturdana.ui

import android.animation.AnimatorInflater
import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.doOnPreDraw
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView
import androidx.navigation.NavOptionsBuilder
import com.google.android.material.card.MaterialCardView
import com.yuch.aturdana.R

object AppMotion {
    const val FEEDBACK = 150L
    const val ENTER = 240L
    const val EXIT = 150L

    fun NavOptionsBuilder.navigationAnimation(context: Context) {
        if (enabled(context)) {
            anim {
                enter = R.animator.navigation_enter
                exit = R.animator.navigation_exit
                popEnter = R.animator.navigation_enter
                popExit = R.animator.navigation_exit
            }
        }
    }

    fun enabled(context: Context): Boolean {
        val systemScale = Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        )
        return systemScale > 0f && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled())
    }

    fun install(root: View, entrance: Boolean = false) {
        root.doOnPreDraw {
            decorate(root)
            if (entrance && enabled(root.context)) revealSections(root)
        }
    }

    private fun decorate(view: View) {
        when {
            view is RecyclerView -> configureList(view)
            view is Button || view is ImageButton ||
                (view is ImageView && view.isClickable) ||
                (view is MaterialCardView && view.isClickable) -> {
                val motionEnabled = enabled(view.context)
                if (view.getTag(R.id.motion_policy) != motionEnabled) {
                    view.stateListAnimator = if (motionEnabled) AnimatorInflater.loadStateListAnimator(
                        view.context, if (view is MaterialCardView) R.animator.press_card else R.animator.press_control
                    ) else null
                    view.setTag(R.id.motion_policy, motionEnabled)
                }
            }
        }
        if (view is ViewGroup && view !is RecyclerView) view.children.forEach(::decorate)
    }

    private fun revealSections(root: View) {
        val container = if (root is ScrollView) root.getChildAt(0) as? ViewGroup else root as? ViewGroup
        val sections = container?.children?.filter {
            it.visibility == View.VISIBLE && it.height > 0 && it.top < root.height
        }?.take(5)?.toList().orEmpty()
        sections.forEachIndexed { index, view ->
            view.animate().cancel()
            view.alpha = 0f
            view.translationY = 12f * view.resources.displayMetrics.density
            view.animate().alpha(1f).translationY(0f)
                .setStartDelay(index * 40L).setDuration(ENTER)
                .setInterpolator(AnimationUtils.loadInterpolator(view.context, R.interpolator.motion_out))
                .withEndAction { view.animate().setStartDelay(0) }.start()
        }
    }

    fun configureList(list: RecyclerView) {
        list.clipToPadding = false
        list.itemAnimator = if (enabled(list.context)) DefaultItemAnimator().apply {
            addDuration = 180
            removeDuration = EXIT
            moveDuration = 200
            supportsChangeAnimations = false
        } else null
    }

    fun bindItem(view: View) = decorate(view)

    fun show(view: View, visible: Boolean) {
        view.animate().cancel()
        view.animate().setStartDelay(0)
        if (visible) {
            val appearing = view.visibility != View.VISIBLE
            view.visibility = View.VISIBLE
            if (appearing && enabled(view.context)) {
                view.alpha = 0f
                view.animate().alpha(1f).setDuration(FEEDBACK).start()
            } else view.alpha = 1f
        } else {
            view.visibility = View.GONE
            view.alpha = 1f
        }
    }

    fun text(view: TextView, value: CharSequence) {
        if (view.text == value) return
        view.animate().cancel()
        view.text = value
        if (enabled(view.context)) {
            if (view.alpha == 1f) view.alpha = 0.75f
            view.animate().alpha(1f).setStartDelay(0).setDuration(180).start()
        } else view.alpha = 1f
    }

    fun cancel(root: View) {
        root.animate().cancel()
        root.stateListAnimator?.jumpToCurrentState()
        root.scaleX = 1f
        root.scaleY = 1f
        root.alpha = 1f
        root.translationX = 0f
        root.translationY = 0f
        if (root is ViewGroup) root.children.forEach(::cancel)
    }
}
