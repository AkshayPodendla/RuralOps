package com.example.ro

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView

class RoleSelectionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Persistent Login Check
        val session = SessionManager(this)
        val token = session.getAccessToken()
        val role = session.getActiveRole()

        if (!token.isNullOrBlank() && !role.isNullOrBlank()) {
            val intent = when (role.uppercase()) {
                "CITIZEN" -> Intent(this, MainActivity::class.java)
                "VAO" -> Intent(this, VaoDashboardActivity::class.java)
                "WORKER" -> Intent(this, WorkerDashboardActivity::class.java)
                else -> null
            }
            if (intent != null) {
                startActivity(intent)
                finish()
                return
            }
        }

        setContentView(R.layout.activity_login1)

        val cardCitizen = findViewById<MaterialCardView>(R.id.cardCitizen)
        val cardVao = findViewById<MaterialCardView>(R.id.cardVAO)
        val cardWorker = findViewById<MaterialCardView>(R.id.cardWorker)

        cardCitizen.setOnClickListener {
            startActivity(Intent(this, CitizenLoginActivity::class.java))
        }

        cardVao.setOnClickListener {
            startActivity(Intent(this, VaoLoginActivity::class.java))
        }

        cardWorker.setOnClickListener {
            startActivity(Intent(this, WorkerLoginActivity::class.java))
        }
    }
}
