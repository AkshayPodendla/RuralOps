package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.*
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class CitizenOnboardingActivity : AppCompatActivity() {

    private var resolvedCitizenId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_citizen_onboarding)

        // No toolbar logic needed for the new full-screen design


        val etPhone = findViewById<TextInputEditText>(R.id.etPhone)
        val btnCheckStatus = findViewById<MaterialButton>(R.id.btnCheckStatus)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val tvCitizenId = findViewById<TextView>(R.id.tvCitizenId)

        val btnRequestKey = findViewById<MaterialButton>(R.id.btnRequestKey)

        val etActivationKey = findViewById<TextInputEditText>(R.id.etActivationKey)
        val etNewPassword = findViewById<TextInputEditText>(R.id.etNewPassword)
        val etConfirmPassword = findViewById<TextInputEditText>(R.id.etConfirmPassword)
        val btnActivate = findViewById<MaterialButton>(R.id.btnActivate)

        val tvGoLogin = findViewById<TextView>(R.id.tvGoLogin)
        tvGoLogin.setOnClickListener {
            startActivity(Intent(this, UnifiedLoginActivity::class.java))
            finish()
        }

        val initialPhone = intent.getStringExtra(EXTRA_PHONE).orEmpty()
        if (initialPhone.isNotBlank()) {
            etPhone.setText(initialPhone)
        }

        btnCheckStatus.setOnClickListener {
            val phone = etPhone.text?.toString()?.trim().orEmpty()
            if (phone.isBlank()) {
                toast("Enter phone number")
                return@setOnClickListener
            }
            if (!phone.all { it.isDigit() } || phone.length != 10) {
                toast("Phone must be exactly 10 digits")
                return@setOnClickListener
            }

            btnCheckStatus.isEnabled = false
            tvStatus.text = "Checking status…"
            tvCitizenId.text = ""
            resolvedCitizenId = null
            btnRequestKey.isEnabled = false

            lifecycleScope.launch {
                try {
                    val res = ApiClient.api.checkStatus(StatusCheckRequest(phoneNumber = phone))

                    if (res.isSuccessful && res.body() != null) {
                        val accounts = res.body()!!
                        val citizen = accounts.firstOrNull { it.accountType == "CITIZEN" }

                        if (citizen == null) {
                            tvStatus.text = "No Citizen account found for this phone."
                            return@launch
                        }

                        val statusText = "Status: ${citizen.status}  | Next: ${citizen.nextAction}"
                        tvStatus.text = statusText

                        resolvedCitizenId = citizen.accountId

                        if (!resolvedCitizenId.isNullOrBlank()) {
                            tvCitizenId.text = "Citizen ID: ${resolvedCitizenId}"
                        }

                        btnRequestKey.isEnabled = citizen.canActivate && !resolvedCitizenId.isNullOrBlank()

                        if (!citizen.activationKey.isNullOrBlank()) {
                            etActivationKey.setText(citizen.activationKey)
                        }

                        if (citizen.status == "PENDING_APPROVAL") {
                            tvStatus.text = tvStatus.text.toString() + "\nAwait VAO approval."
                        }

                        if (citizen.status == "ACTIVE") {
                            tvStatus.text = tvStatus.text.toString() + "\nAccount already active. You can login."
                        }

                    } else {
                        tvStatus.text = ApiErrorParser.message(res)
                    }
                } catch (e: Exception) {
                    tvStatus.text = e.message ?: "Network error"
                } finally {
                    btnCheckStatus.isEnabled = true
                }
            }
        }

        btnRequestKey.setOnClickListener {
            val citizenId = resolvedCitizenId
            if (citizenId.isNullOrBlank()) {
                toast("Check status first")
                return@setOnClickListener
            }

            btnRequestKey.isEnabled = false
            lifecycleScope.launch {
                try {
                    val res = ApiClient.api.requestActivationKey(
                        ActivationRequest(accountType = "CITIZEN", accountId = citizenId)
                    )
                    if (res.isSuccessful) {
                        toast("New activation key generated. Fetching...")
                        // Automatically re-fetch status to grab the new key
                        btnCheckStatus.performClick()
                    } else {
                        toast(ApiErrorParser.message(res))
                    }
                } catch (e: Exception) {
                    toast(e.message ?: "Network error")
                } finally {
                    btnRequestKey.isEnabled = true
                }
            }
        }

        btnActivate.setOnClickListener {
            val citizenId = resolvedCitizenId
            if (citizenId.isNullOrBlank()) {
                toast("Check status first")
                return@setOnClickListener
            }

            val key = etActivationKey.text?.toString()?.trim().orEmpty()
            val pass = etNewPassword.text?.toString().orEmpty()
            val confirm = etConfirmPassword.text?.toString().orEmpty()

            when {
                key.isBlank() -> toast("Enter activation key")
                pass.length < 8 -> toast("Password must be at least 8 characters")
                pass != confirm -> toast("Passwords do not match")
                else -> {
                    btnActivate.isEnabled = false
                    lifecycleScope.launch {
                        try {
                            val res = ApiClient.api.activateCitizen(
                                CitizenActivationRequest(
                                    citizenId = citizenId,
                                    activationKey = key,
                                    password = pass,
                                    confirmPassword = confirm
                                )
                            )

                            if (res.isSuccessful) {
                                toast("Account activated. Please login.")
                                startActivity(Intent(this@CitizenOnboardingActivity, UnifiedLoginActivity::class.java))
                                finish()
                            } else {
                                toast(ApiErrorParser.message(res))
                            }
                        } catch (e: Exception) {
                            toast(e.message ?: "Network error")
                        } finally {
                            btnActivate.isEnabled = true
                        }
                    }
                }
            }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    companion object {
        const val EXTRA_PHONE = "extra_phone"
    }
}
