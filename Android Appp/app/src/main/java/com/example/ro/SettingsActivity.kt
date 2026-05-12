package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.ro.api.ApiClient
import com.google.android.material.switchmaterial.SwitchMaterial

class SettingsActivity : AppCompatActivity() {

    private val languageOptions: List<Pair<String, String>> = listOf(
        "English" to "en",
        "Hindi" to "hi",
        "Tamil" to "ta",
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        val settings = SettingsManager(this)
        AppCompatDelegate.setDefaultNightMode(settings.getThemeMode().toNightMode())

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        // Notifications toggle
        val switchNotifications = findViewById<SwitchMaterial>(R.id.switchNotifications)
        switchNotifications.isChecked = settings.isNotificationsEnabled()
        switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            settings.setNotificationsEnabled(isChecked)
        }

        // Language row
        val tvLanguageValue = findViewById<TextView>(R.id.tvLanguageValue)
        tvLanguageValue.text = displayLanguage(settings.getLanguageTag())
        findViewById<View>(R.id.rowLanguage).setOnClickListener {
            showLanguageDialog(settings, tvLanguageValue)
        }

        // Theme spinner
        val spinnerTheme = findViewById<Spinner>(R.id.spinnerTheme)
        val themeLabels = listOf("Default", "Light", "Dark")
        spinnerTheme.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, themeLabels)

        val currentTheme = settings.getThemeMode()
        spinnerTheme.setSelection(
            when (currentTheme) {
                SettingsManager.ThemeMode.DEFAULT -> 0
                SettingsManager.ThemeMode.LIGHT -> 1
                SettingsManager.ThemeMode.DARK -> 2
            }
        )
        spinnerTheme.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val mode = when (position) {
                    1 -> SettingsManager.ThemeMode.LIGHT
                    2 -> SettingsManager.ThemeMode.DARK
                    else -> SettingsManager.ThemeMode.DEFAULT
                }

                if (mode != settings.getThemeMode()) {
                    settings.setThemeMode(mode)
                    AppCompatDelegate.setDefaultNightMode(mode.toNightMode())
                    recreate()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        // Remaining rows: Coming soon
        val comingSoonClick = View.OnClickListener {
            Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.rowChangePassword).setOnClickListener(comingSoonClick)
        findViewById<View>(R.id.rowHelpFaq).setOnClickListener(comingSoonClick)
        findViewById<View>(R.id.rowContactSupport).setOnClickListener(comingSoonClick)
        findViewById<View>(R.id.rowPrivacyPolicy).setOnClickListener(comingSoonClick)

        // Logout
        findViewById<View>(R.id.rowLogout).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout") { _, _ ->
                    val currentRole = SessionManager(this).getActiveRole() ?: "CITIZEN"
                    SessionManager(this).clear()
                    val intent = Intent(this, UnifiedLoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun showLanguageDialog(settings: SettingsManager, tvLanguageValue: TextView) {
        val current = settings.getLanguageTag()
        val currentIndex = languageOptions.indexOfFirst { it.second == current }.coerceAtLeast(0)
        val labels = languageOptions.map { it.first }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Language")
            .setSingleChoiceItems(labels, currentIndex) { dialog, which ->
                val tag = languageOptions[which].second
                if (tag != settings.getLanguageTag()) {
                    settings.setLanguageTag(tag)
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                    tvLanguageValue.text = displayLanguage(tag)
                    recreate()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun displayLanguage(tag: String): String {
        return languageOptions.firstOrNull { it.second == tag }?.first ?: "English"
    }
}
