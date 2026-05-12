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

class WorkerLoginActivity : AppCompatActivity() {

    private data class WorkerCredential(
        val email: String,
        val phoneNumber: String,
        val password: String,
    )

    private val workerCredentials: List<WorkerCredential> = listOf(
        WorkerCredential(
            email = "worker1@example.com",
            phoneNumber = "6666666666",
            password = "Worker@123",
        ),
        WorkerCredential(
            email = "worker2@example.com",
            phoneNumber = "5555555555",
            password = "Worker@123",
        ),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login_worker)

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
                identifier.isBlank() -> toast("Enter phone number or worker email")
                identifier.all { it.isDigit() } && identifier.length != 10 -> toast("Phone must be exactly 10 digits")
                identifier.contains("@") && !identifier.lowercase().endsWith("@gmail.com") -> toast("Email must be a @gmail.com address")
                password.isBlank() -> toast("Enter password")
                else -> {
                    val phoneNumber = when {
                        identifier.all { it.isDigit() } -> identifier
                        identifier.contains("@") -> workerCredentials
                            .firstOrNull { it.email.equals(identifier, ignoreCase = true) }
                            ?.phoneNumber
                        else -> null
                    }

                    if (phoneNumber.isNullOrBlank()) {
                        toast("Use worker phone number (or one of the configured worker emails)")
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

                            if (activeRole != "WORKER" && (initial.roles?.contains("WORKER") == true)) {
                                val switchRes = ApiClient.api.switchRole(
                                    authorization = "Bearer $accessToken",
                                    request = RoleSwitchRequest(role = "WORKER")
                                )

                                if (switchRes.isSuccessful && switchRes.body() != null) {
                                    val switched = switchRes.body()!!
                                    accessToken = switched.accessToken
                                    activeRole = switched.activeRole
                                    accountId = switched.accountId
                                    villageId = switched.villageId
                                }
                            }

                            if (activeRole != "WORKER") {
                                toast("This account is not Worker. Logged role: $activeRole")
                                return@launch
                            }

                            val session = SessionManager(this@WorkerLoginActivity)
                            session.saveLogin(
                                accessToken = accessToken,
                                refreshToken = refreshToken,
                                activeRole = activeRole,
                                accountId = accountId,
                                villageId = villageId
                            )

                            startActivity(Intent(this@WorkerLoginActivity, WorkerDashboardActivity::class.java))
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
