package com.yuch.aturdana.ui

import android.content.Context
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.yuch.aturdana.R

class MotionDialogBuilder(context: Context) : MaterialAlertDialogBuilder(context) {
    override fun create(): AlertDialog = super.create().also {
        it.window?.setWindowAnimations(if (AppMotion.enabled(context)) R.style.Animation_AturDana_Dialog else 0)
    }
}
