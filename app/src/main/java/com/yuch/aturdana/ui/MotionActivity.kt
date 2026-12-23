package com.yuch.aturdana.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.yuch.aturdana.R

abstract class MotionActivity : AppCompatActivity() {
    protected open val animateEntrance = true
    private var restoring = false

    override fun onCreate(savedInstanceState: Bundle?) {
        restoring = savedInstanceState != null
        super.onCreate(savedInstanceState)
        window.setWindowAnimations(if (AppMotion.enabled(this)) R.style.Animation_AturDana_Window else 0)
    }

    override fun setContentView(view: View?) {
        super.setContentView(view)
        view?.let { AppMotion.install(it, animateEntrance && !restoring) }
    }

    override fun onResume() {
        super.onResume()
        findViewById<View>(android.R.id.content)?.let { AppMotion.install(it) }
        if (!AppMotion.enabled(this)) {
            window.setWindowAnimations(0)
            findViewById<View>(android.R.id.content)?.let(AppMotion::cancel)
        }
    }

    override fun onDestroy() {
        findViewById<View>(android.R.id.content)?.let(AppMotion::cancel)
        super.onDestroy()
    }
}
