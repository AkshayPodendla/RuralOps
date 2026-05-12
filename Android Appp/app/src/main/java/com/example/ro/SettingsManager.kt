package com.example.ro

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

class SettingsManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun getLanguageTag(): String = prefs.getString(KEY_LANGUAGE_TAG, "en") ?: "en"

    fun setLanguageTag(languageTag: String) {
        prefs.edit().putString(KEY_LANGUAGE_TAG, languageTag).apply()
    }

    fun getThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.DEFAULT.name) ?: ThemeMode.DEFAULT.name
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.DEFAULT)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    enum class ThemeMode {
        DEFAULT,
        LIGHT,
        DARK;

        fun toNightMode(): Int {
            return when (this) {
                DEFAULT -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                DARK -> AppCompatDelegate.MODE_NIGHT_YES
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "ro_settings"
        private const val KEY_NOTIFICATIONS_ENABLED = "notificationsEnabled"
        private const val KEY_LANGUAGE_TAG = "languageTag"
        private const val KEY_THEME_MODE = "themeMode"
    }
}
