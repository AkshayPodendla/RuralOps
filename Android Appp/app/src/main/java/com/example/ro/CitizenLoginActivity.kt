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
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class CitizenLoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login_citizen)

        val etIdentifier = findViewById<TextInputEditText>(R.id.etIdentifier)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin = findViewById<MaterialButton>(R.id.btnLogin)
        val tvSignupLink = findViewById<TextView>(R.id.tvSignupLink)
        val tvActivateLink = findViewById<TextView>(R.id.tvActivateLink)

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

            when {
                identifier.isBlank() -> toast("Enter phone number")
                !identifier.all { it.isDigit() } -> toast("Phone must contain only digits")
                identifier.length != 10 -> toast("Phone must be exactly 10 digits")
                password.isBlank() -> toast("Enter password")
                else -> {
                    btnLogin.isEnabled = false
                    lifecycleScope.launch {
                        try {
                            val res = ApiClient.api.login(
                                LoginRequest(phoneNumber = identifier, password = password)
                            )

                            if (res.isSuccessful && res.body() != null) {
                                val data = res.body()!!

                                if (data.activeRole != "CITIZEN") {
                                    toast("This app login is for Citizen only. Logged role: ${data.activeRole}")
                                    return@launch
                                }

                                val session = SessionManager(this@CitizenLoginActivity)

                                session.saveLogin(
                                    accessToken = data.accessToken,
                                    refreshToken = data.refreshToken,
                                    activeRole = data.activeRole,
                                    accountId = data.accountId,
                                    villageId = data.villageId
                                )
                                session.savePhone(identifier)

                                // Fetch citizen name for the Home screen
                                try {
                                    val dashRes = ApiClient.api.getCitizenDashboard(
                                        authorization = "Bearer ${data.accessToken}"
                                    )
                                    if (dashRes.isSuccessful) {
                                        session.saveCitizenName(dashRes.body()?.citizenName)
                                    }
                                } catch (_: Exception) {
                                    // ignore
                                }

                                startActivity(Intent(this@CitizenLoginActivity, MainActivity::class.java))
                                finish()
                            } else {
                                toast(ApiErrorParser.message(res))
                            }
                        } catch (e: Exception) {
                            toast(e.message ?: "Network error")
                        } finally {
                            btnLogin.isEnabled = true
                        }
                    }
                }
            }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
