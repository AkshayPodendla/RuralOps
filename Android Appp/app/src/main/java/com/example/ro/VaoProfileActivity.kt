package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class VaoProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_vao_profile)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val session = SessionManager(this)

        val name = session.getCitizenName()?.takeIf { it.isNotBlank() } ?: "VAO"
        findViewById<TextView>(R.id.tvVaoName).text = name

        setupVaoBottomNav(R.id.nav_vao_profile)
    }
}
