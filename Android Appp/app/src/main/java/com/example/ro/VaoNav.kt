package com.example.ro

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

fun AppCompatActivity.setupVaoBottomNav(selectedItemId: Int) {
    val bottomNav = findViewById<BottomNavigationView>(R.id.vaoBottomNav) ?: return

    bottomNav.selectedItemId = selectedItemId
    bottomNav.setOnItemSelectedListener { item ->
        if (item.itemId == selectedItemId) return@setOnItemSelectedListener true

        val target = when (item.itemId) {
            R.id.nav_vao_home -> VaoDashboardActivity::class.java
            R.id.nav_vao_citizens -> VaoCitizenApprovalsActivity::class.java
            R.id.nav_vao_complaints -> VaoComplaintsActivity::class.java
            R.id.nav_vao_workers -> VaoWorkersActivity::class.java
            R.id.nav_vao_profile -> VaoProfileActivity::class.java
            else -> null
        }

        if (target != null) {
            startActivity(
                Intent(this, target).apply {
                    addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                }
            )
        }

        // Returning false prevents the current screen's selected tab from changing.
        false
    }
}
