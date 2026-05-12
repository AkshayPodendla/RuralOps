package com.example.ro

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import coil.load
import android.content.Intent
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.ComplaintResponse
import kotlinx.coroutines.launch

class ComplaintDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_complaint_detail)

        // 1. Get Data from Intent
        val rawId = intent.getStringExtra("id") ?: "CPT0000"
        val id = rawId.removePrefix("#")

        val title = intent.getStringExtra("title") ?: "No Title"
        val location = intent.getStringExtra("location") ?: "Unknown"
        val date = intent.getStringExtra("date") ?: ""
        val time = intent.getStringExtra("time") ?: ""
        val status = intent.getStringExtra("status") ?: "Registered"
        val priority = intent.getStringExtra("priority") ?: "Low"
        val imageUrls = intent.getStringArrayListExtra("imageUrls") ?: arrayListOf()

        // 2. Initialize Basic UI
        findViewById<TextView>(R.id.tvId).text = id
        findViewById<TextView>(R.id.tvTitle).text = title
        findViewById<TextView>(R.id.tvLocation).text = location
        findViewById<TextView>(R.id.tvDate).text = "$date • $time"
        findViewById<TextView>(R.id.tvStatus).text = status
        findViewById<TextView>(R.id.tvPriority).text = "$priority Priority"

        val iv = findViewById<ImageView>(R.id.ivImage)
        val firstUrl = imageUrls.firstOrNull()
        if (!firstUrl.isNullOrBlank()) {
            iv.load(firstUrl) {
                placeholder(R.drawable.ic_trash)
                error(R.drawable.ic_trash)
                crossfade(true)
            }
        } else {
            iv.setImageResource(R.drawable.ic_trash)
        }

        iv.setOnClickListener {
            if (imageUrls.isNotEmpty()) {
                val intent = Intent(this, ComplaintImagesActivity::class.java).apply {
                    putStringArrayListExtra("imageUrls", imageUrls)
                }
                startActivity(intent)
            }
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        loadFullDetails(id)

        // 3. Timeline Elements
        val dots = listOf(
            findViewById<View>(R.id.dot1),
            findViewById<View>(R.id.dot2),
            findViewById<View>(R.id.dot3),
            findViewById<View>(R.id.dot4)
        )
        val lines = listOf(
            findViewById<View>(R.id.line1),
            findViewById<View>(R.id.line2),
            findViewById<View>(R.id.line3)
        )

        // 4. Update Timeline based on Status
        updateTimeline(status, dots, lines)
    }

    private fun updateTimeline(status: String, dots: List<View>, lines: List<View>) {
        val green = ContextCompat.getColor(this, R.color.green_primary)
        val grey = Color.parseColor("#DDDDDD")

        // Reset all first
        dots.forEach { it.setBackgroundResource(R.drawable.bg_timeline_dot_inactive) }
        lines.forEach { it.setBackgroundColor(grey) }

        val s = status.uppercase().replace(" ", "_")

        when (s) {
            "REGISTERED", "PENDING" -> {
                dots[0].setBackgroundResource(R.drawable.bg_timeline_dot_active_blue)
            }
            "ASSIGNED" -> {
                dots[0].setBackgroundResource(R.drawable.bg_timeline_dot_active_green)
                dots[1].setBackgroundResource(R.drawable.bg_timeline_dot_active_blue)
                lines[0].setBackgroundColor(green)
            }
            "IN_PROGRESS" -> {
                dots[0].setBackgroundResource(R.drawable.bg_timeline_dot_active_green)
                dots[1].setBackgroundResource(R.drawable.bg_timeline_dot_active_green)
                dots[2].setBackgroundResource(R.drawable.bg_timeline_dot_active_blue)
                lines[0].setBackgroundColor(green)
                lines[1].setBackgroundColor(green)
            }
            "RESOLVED", "VERIFIED", "CLOSED" -> {
                dots.forEach { it.setBackgroundResource(R.drawable.bg_timeline_dot_active_green) }
                lines.forEach { it.setBackgroundColor(green) }
            }
        }
    }

    private fun loadFullDetails(complaintId: String) {
        val token = SessionManager(this).getAccessToken() ?: return
        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getCitizenComplaintDetails("Bearer $token", complaintId)
                if (res.isSuccessful && res.body() != null) {
                    val c = res.body()!!
                    updateUiWithDetails(c)
                }
            } catch (_: Exception) {}
        }
    }

    private fun updateUiWithDetails(c: ComplaintResponse) {
        findViewById<TextView>(R.id.tvStatus).text = c.status?.replace("_", " ") ?: "Registered"
        findViewById<TextView>(R.id.tvDescription).text = c.description ?: ""
        
        // Show proof if available
        val afterUrl = c.afterImageUrl
        if (!afterUrl.isNullOrBlank()) {
            findViewById<View>(R.id.proofSection).visibility = View.VISIBLE
            val ivProof = findViewById<ImageView>(R.id.ivProof)
            ivProof.load(resolveMediaUrl(afterUrl)) {
                placeholder(R.drawable.ic_launcher_foreground)
                crossfade(true)
            }
            ivProof.setOnClickListener {
                showImagePopup(resolveMediaUrl(afterUrl))
            }
            
            val tvNotes = findViewById<TextView>(R.id.tvWorkerNotes)
            tvNotes.text = c.workerNotes ?: "Task completed successfully."
        }


        // Re-run timeline update
        updateTimeline(c.status ?: "Registered", 
            listOf(findViewById(R.id.dot1), findViewById(R.id.dot2), findViewById(R.id.dot3), findViewById(R.id.dot4)),
            listOf(findViewById(R.id.line1), findViewById(R.id.line2), findViewById(R.id.line3))
        )
    }

    private fun resolveMediaUrl(url: String): String {
        if (url.startsWith("http")) return url
        return ApiClient.getCurrentBaseUrl() + url.removePrefix("/")
    }

    private fun showImagePopup(url: String) {
        val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setContentView(R.layout.dialog_full_image)
        val iv = dialog.findViewById<ImageView>(R.id.fullImage)
        iv.load(url)
        iv.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
}