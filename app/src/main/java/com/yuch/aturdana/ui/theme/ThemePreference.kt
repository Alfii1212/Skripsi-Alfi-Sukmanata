package com.yuch.aturdana.ui.theme

import android.content.Context
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import com.yuch.aturdana.R

enum class ThemeMode(val storedValue: String, val nightMode: Int, @StringRes val label: Int) {
    SYSTEM("system", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, R.string.theme_system),
    LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO, R.string.theme_light),
    DARK("dark", AppCompatDelegate.MODE_NIGHT_YES, R.string.theme_dark);

    companion object {
        fun fromStoredValue(value: String?): ThemeMode = entries.firstOrNull { it.storedValue == value } ?: SYSTEM
    }
}

class ThemePreference(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("appearance", Context.MODE_PRIVATE)

    fun get(): ThemeMode = ThemeMode.fromStoredValue(preferences.getString(KEY, null))

    fun applySaved() {
        AppCompatDelegate.setDefaultNightMode(get().nightMode)
    }

    fun set(mode: ThemeMode) {
        preferences.edit().putString(KEY, mode.storedValue).apply()
        AppCompatDelegate.setDefaultNightMode(mode.nightMode)
    }

    private companion object { const val KEY = "theme_mode" }
}
