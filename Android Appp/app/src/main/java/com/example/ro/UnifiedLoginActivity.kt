package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.LoginRequest
import com.example.ro.api.RoleSwitchRequest
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class UnifiedLoginActivity : AppCompatActivity() {

    // Preset credentials for VAO/Worker if backend doesn't support direct phone login for them yet
    // Note: These are kept for compatibility with the user's current backend/dev state
    private data class SpecialCredential(
        val email: String,
        val phoneNumber: String,
        val role: String
    )

    private val specialCredentials = listOf(
        SpecialCredential("shivashankarnandharam@gmail.com", "9999999999", "VAO"),
        SpecialCredential("vao2@example.com", "8888888888", "VAO"),
        SpecialCredential("worker1@example.com", "6666666666", "WORKER"),
        SpecialCredential("worker2@example.com", "5555555555", "WORKER")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login_unified)

        val etIdentifier = findViewById<TextInputEditText>(R.id.etIdentifier)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin = findViewById<MaterialButton>(R.id.btnLogin)
        val tvSignupLink = findViewById<TextView>(R.id.tvSignupLink)
        val tvActivateLink = findViewById<TextView>(R.id.tvActivateLink)
        val loadingOverlay = findViewById<android.view.View>(R.id.loadingOverlay)

        tvSignupLink.setOnClickListener {
            startActivity(Intent(this, Signup::class.java))
        }

        tvActivateLink.setOnClickListener {
            val phone = etIdentifier.text?.toString()?.trim().orEmpty()
            val intent = Intent(this, CitizenOnboardingActivity::class.java)
            if (phone.length == 10 && phone.all { it.isDigit() }) {
                intent.putExtra(CitizenOnboardingActivity.EXTRA_PHONE, phone)
            }
            startActivity(intent)
        }

        btnLogin.setOnClickListener {
            val identifier = etIdentifier.text?.toString()?.trim().orEmpty()
            val password = etPassword.text?.toString().orEmpty()

            if (identifier.isBlank() || password.isBlank()) {
                toast("Please enter all credentials")
                return@setOnClickListener
            }

            if (identifier.length != 10 || !identifier.all { it.isDigit() }) {
                toast("Please enter a valid 10-digit phone number")
                return@setOnClickListener
            }

            val finalPhone = identifier

            btnLogin.isEnabled = false
            loadingOverlay.visibility = android.view.View.VISIBLE

            lifecycleScope.launch {
                try {
                    val res = ApiClient.api.login(LoginRequest(finalPhone, password))

                    if (res.isSuccessful && res.body() != null) {
                        val loginData = res.body()!!
                        handleSuccessfulLogin(loginData, finalPhone)
                    } else {
                        toast(ApiErrorParser.message(res))
                        loadingOverlay.visibility = android.view.View.GONE
                    }
                } catch (e: Exception) {
                    toast("Network error: ${e.message}")
                    loadingOverlay.visibility = android.view.View.GONE
                } finally {
                    btnLogin.isEnabled = true
                }
            }
        }
    }

    private suspend fun handleSuccessfulLogin(data: com.example.ro.api.LoginResponse, phone: String) {
        val session = SessionManager(this)
        var accessToken = data.accessToken
        var activeRole = data.activeRole ?: "CITIZEN"
        var accountId = data.accountId ?: ""
        var villageId = data.villageId

        // Logic for role detection and switching if needed
        // If the user has multiple roles, the backend might return CITIZEN as default.
        // If they are a known VAO or WORKER, we might want to switch them automatically if they logged in with special email.
        
        val preset = specialCredentials.firstOrNull { it.phoneNumber == phone }
        if (preset != null && activeRole != preset.role) {
            // Try to switch role to the intended one if available
            if (data.roles?.contains(preset.role) == true) {
                val switchRes = ApiClient.api.switchRole("Bearer $accessToken", RoleSwitchRequest(preset.role))
                if (switchRes.isSuccessful && switchRes.body() != null) {
                    val switched = switchRes.body()!!
                    accessToken = switched.accessToken
                    activeRole = switched.activeRole
                    accountId = switched.accountId
                    villageId = switched.villageId
                }
            }
        }

        // Save session
        session.saveLogin(accessToken, data.refreshToken, activeRole, accountId, villageId)
        session.savePhone(phone)

        // Route to appropriate dashboard
        val intent = when (activeRole.uppercase()) {
            "VAO" -> Intent(this, VaoDashboardActivity::class.java)
            "WORKER" -> Intent(this, WorkerDashboardActivity::class.java)
            else -> {
                // For citizens, fetch name first if possible
                try {
                    val dashRes = ApiClient.api.getCitizenDashboard("Bearer $accessToken")
                    if (dashRes.isSuccessful) {
                        session.saveCitizenName(dashRes.body()?.citizenName)
                    }
                } catch (_: Exception) {}
                Intent(this, MainActivity::class.java)
            }
        }

        startActivity(intent)
        finish()
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
