package com.example.ro

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class NotificationsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        // Back button
        findViewById<ImageView>(R.id.btnNotificationsBack)?.setOnClickListener { finish() }

        // Set title or empty state text to "Coming Soon"
        findViewById<TextView>(R.id.tvNotificationsEmpty)?.apply {
            visibility = View.VISIBLE
            text = "Notification Center: Coming Soon!"
        }

        // Hide RecyclerView since it's not being used for now
        findViewById<View>(R.id.rvNotifications)?.visibility = View.GONE

        // Show toast
        Toast.makeText(this, "Notification Center: Coming Soon!", Toast.LENGTH_SHORT).show()
    }
}
