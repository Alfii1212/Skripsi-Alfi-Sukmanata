package com.yuch.aturdana.ui

import android.os.Bundle
import android.view.View
import androidx.annotation.LayoutRes
import androidx.fragment.app.Fragment

abstract class MotionFragment(@LayoutRes layout: Int = 0) : Fragment(layout) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        AppMotion.install(view)
    }

    override fun onResume() {
        super.onResume()
        view?.let { AppMotion.install(it) }
        if (!AppMotion.enabled(requireContext())) {
            enterTransition = null
            exitTransition = null
            view?.let(AppMotion::cancel)
        }
    }

    override fun onDestroyView() {
        view?.let(AppMotion::cancel)
        super.onDestroyView()
    }
}
