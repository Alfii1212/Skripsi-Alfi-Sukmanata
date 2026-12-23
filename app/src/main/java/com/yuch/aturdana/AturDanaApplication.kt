package com.yuch.aturdana

import android.app.Application
import com.yuch.aturdana.ui.theme.ThemePreference

class AturDanaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemePreference(this).applySaved()
        com.google.firebase.auth.FirebaseAuth.getInstance().addAuthStateListener {
            com.yuch.aturdana.data.ReminderScheduler.schedule(this)
        }
    }
}
