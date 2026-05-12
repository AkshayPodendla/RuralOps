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

class VaoLoginActivity : AppCompatActivity() {

    private data class VaoCredential(
        val email: String,
        val phoneNumber: String,
        val password: String,
    )

    private val vaoCredentials: List<VaoCredential> = listOf(
        VaoCredential(
            email = "shivashankarnandharam@gmail.com",
            phoneNumber = "9999999999",
            password = "Shankar@123",
        ),
        VaoCredential(
            email = "vao2@example.com",
            phoneNumber = "8888888888",
            password = "Vao@123",
        ),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login_vao)

        val etIdentifier = findViewById<TextInputEditText>(R.id.etIdentifier)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin = findViewById<MaterialButton>(R.id.btnLogin)
        val tvSignupLink = findViewById<TextView>(R.id.tvSignupLink)

        tvSignupLink.setOnClickListener {
            startActivity(Intent(this, Signup::class.java))
        }

        btnLogin.setOnClickListener {
            val identifier = etIdentifier.text?.toString()?.trim().orEmpty()
            val password = etPassword.text?.toString().orEmpty()

            when {
                identifier.isBlank() -> toast("Enter email or phone number")
                identifier.all { it.isDigit() } && identifier.length != 10 -> toast("Phone must be exactly 10 digits")
                identifier.contains("@") && !identifier.lowercase().endsWith("@gmail.com") -> toast("Email must be a @gmail.com address")
                password.isBlank() -> toast("Enter password")
                else -> {
                    val phoneNumber = when {
                        identifier.all { it.isDigit() } -> identifier
                        identifier.contains("@") -> vaoCredentials
                            .firstOrNull { it.email.equals(identifier, ignoreCase = true) }
                            ?.phoneNumber
                        else -> null
                    }

                    if (phoneNumber.isNullOrBlank()) {
                        toast("Use VAO phone number (or one of the configured VAO emails)")
                        return@setOnClickListener
                    }

                    btnLogin.isEnabled = false
                    lifecycleScope.launch {
                        try {
                            val res = ApiClient.api.login(
                                LoginRequest(phoneNumber = phoneNumber, password = password)
                            )

                            if (!res.isSuccessful || res.body() == null) {
                                toast(ApiErrorParser.message(res))
                                return@launch
                            }

                            val initial = res.body()!!

                            var accessToken = initial.accessToken
                            val refreshToken = initial.refreshToken
                            var activeRole = initial.activeRole
                            var accountId = initial.accountId
                            var villageId = initial.villageId

                            if (activeRole != "VAO" && (initial.roles?.contains("VAO") == true)) {
                                val switchRes = ApiClient.api.switchRole(
                                    authorization = "Bearer $accessToken",
                                    request = RoleSwitchRequest(role = "VAO")
                                )

                                if (switchRes.isSuccessful && switchRes.body() != null) {
                                    val switched = switchRes.body()!!
                                    accessToken = switched.accessToken
                                    activeRole = switched.activeRole
                                    accountId = switched.accountId
                                    villageId = switched.villageId
                                }
                            }

                            if (activeRole != "VAO") {
                                toast("This account is not VAO. Logged role: $activeRole")
                                return@launch
                            }

                            val session = SessionManager(this@VaoLoginActivity)
                            session.saveLogin(
                                accessToken = accessToken,
                                refreshToken = refreshToken,
                                activeRole = activeRole,
                                accountId = accountId,
                                villageId = villageId
                            )

                            startActivity(Intent(this@VaoLoginActivity, VaoDashboardActivity::class.java))
                            finish()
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
