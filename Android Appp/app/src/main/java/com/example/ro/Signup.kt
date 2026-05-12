package com.example.ro

import android.graphics.Color
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider

class Signup : AppCompatActivity() {

    private lateinit var viewModel: SignupViewModel
    private var currentStep = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        viewModel = ViewModelProvider(this).get(SignupViewModel::class.java)

        val tvLoginLink = findViewById<com.google.android.material.button.MaterialButton>(R.id.tvLoginLink)
        val tvActivateLink = findViewById<android.widget.TextView>(R.id.tvActivateLink)

        tvLoginLink.setOnClickListener {
            android.content.Intent(this, UnifiedLoginActivity::class.java).also {
                startActivity(it)
            }
        }

        tvActivateLink.setOnClickListener {
            android.content.Intent(this, CitizenOnboardingActivity::class.java).also {
                startActivity(it)
            }
        }

        if (savedInstanceState == null) {
            showFragment(SignupIdentityFragment())
        }
    }

    fun goToNextStep() {
        when (currentStep) {
            1 -> {
                currentStep = 2
                updateStepperUI()
                showFragment(SignupDocumentsFragment())
            }
            2 -> {
                currentStep = 3
                updateStepperUI()
                showFragment(SignupConfirmFragment())
            }
        }
    }

    fun goToPreviousStep() {
        when (currentStep) {
            2 -> {
                currentStep = 1
                updateStepperUI()
                showFragment(SignupIdentityFragment())
            }
            3 -> {
                currentStep = 2
                updateStepperUI()
                showFragment(SignupDocumentsFragment())
            }
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            .replace(R.id.signupFragmentContainer, fragment)
            .commit()
    }

    private fun updateStepperUI() {
        val s1C = findViewById<FrameLayout>(R.id.step1Circle)
        val s1T = findViewById<TextView>(R.id.step1Text)
        val s2C = findViewById<FrameLayout>(R.id.step2Circle)
        val s2T = findViewById<TextView>(R.id.step2Text)
        val s3C = findViewById<FrameLayout>(R.id.step3Circle)
        val s3T = findViewById<TextView>(R.id.step3Text)

        // Reset
        s1C.setBackgroundResource(R.drawable.bg_circle_step_inactive)
        s1T.setTextColor(Color.parseColor("#8E949E"))
        s2C.setBackgroundResource(R.drawable.bg_circle_step_inactive)
        s2T.setTextColor(Color.parseColor("#8E949E"))
        s3C.setBackgroundResource(R.drawable.bg_circle_step_inactive)
        s3T.setTextColor(Color.parseColor("#8E949E"))

        // Set Active
        when (currentStep) {
            1 -> {
                s1C.setBackgroundResource(R.drawable.bg_circle_step_active)
                s1T.setTextColor(Color.parseColor("#0F1115"))
            }
            2 -> {
                s2C.setBackgroundResource(R.drawable.bg_circle_step_active)
                s2T.setTextColor(Color.parseColor("#0F1115"))
            }
            3 -> {
                s3C.setBackgroundResource(R.drawable.bg_circle_step_active)
                s3T.setTextColor(Color.parseColor("#0F1115"))
            }
        }
    }
}
