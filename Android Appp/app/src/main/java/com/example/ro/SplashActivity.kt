package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // The CircularProgressIndicator and LinearProgressIndicator 
        // are both indeterminate, so they will animate automatically.

        // Wait for 3 seconds before navigating
        Handler(Looper.getMainLooper()).postDelayed({
            navigateToNextScreen()
        }, 3000)
    }

    private fun navigateToNextScreen() {
        val session = SessionManager(this)
        val token = session.getAccessToken()
        val role = session.getActiveRole()

        if (!token.isNullOrBlank() && !role.isNullOrBlank()) {
            // Already logged in, go to appropriate dashboard
            val intent = when (role.uppercase()) {
                "VAO" -> Intent(this, VaoDashboardActivity::class.java)
                "WORKER" -> Intent(this, WorkerDashboardActivity::class.java)
                else -> Intent(this, MainActivity::class.java)
            }
            startActivity(intent)
        } else {
            // Not logged in, go to login screen
            val intent = Intent(this, UnifiedLoginActivity::class.java)
            startActivity(intent)
        }
        finish()
    }
}
