package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.ComplaintResponse
import com.example.ro.vao.VaoComplaintsListFragment
import kotlinx.coroutines.launch

class VaoAssignedComplaintDetailActivity : AppCompatActivity() {

    fun showImagePopup(imageUrl: String?) {
        if (imageUrl.isNullOrBlank()) return
        val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setContentView(R.layout.dialog_full_image)
        val iv = dialog.findViewById<ImageView>(R.id.fullImage)
        iv.load(imageUrl)
        iv.setOnClickListener { dialog.dismiss() }
        dialog.findViewById<View>(R.id.fullImage).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private var complaintId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_assigned_complaint_details_to_vao)

        complaintId = intent.getStringExtra(VaoComplaintsListFragment.EXTRA_COMPLAINT_ID)

        findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener { finish() }

        loadDetails()

        findViewById<Button>(R.id.btnReassign)?.setOnClickListener {
            val id = complaintId
            if (id.isNullOrBlank()) {
                toast("Missing complaint")
                return@setOnClickListener
            }
            startActivity(
                Intent(this, VaoAssignWorkerActivity::class.java)
                    .putExtra(VaoComplaintsListFragment.EXTRA_COMPLAINT_ID, id)
            )
        }

        findViewById<Button>(R.id.btnResolved)?.setOnClickListener {
            val id = complaintId
            val token = SessionManager(this).getAccessToken()
            if (id.isNullOrBlank() || token.isNullOrBlank()) {
                toast("Missing complaint or session")
                return@setOnClickListener
            }

            val btn = findViewById<Button>(R.id.btnResolved)
            btn?.isEnabled = false

            lifecycleScope.launch {
                try {
                    val res = ApiClient.api.closeVaoComplaint(
                        authorization = "Bearer $token",
                        complaintId = id,
                    )

                    if (res.isSuccessful) {
                        toast("Moved to Resolved")
                        setResult(RESULT_OK)
                        finish()
                    } else {
                        toast(ApiErrorParser.message(res))
                    }
                } catch (e: Exception) {
                    toast(e.message ?: "Network error")
                } finally {
                    btn?.isEnabled = true
                }
            }
        }
    }

    private fun loadDetails() {
        val id = complaintId
        val token = SessionManager(this).getAccessToken()
        if (id.isNullOrBlank() || token.isNullOrBlank()) return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getVaoComplaintDetails(
                    authorization = "Bearer $token",
                    complaintId = id
                )

                if (res.isSuccessful && res.body() != null) {
                    val c = res.body()!!
                    findViewById<TextView>(R.id.txtTitleDetail)?.text = c.category ?: "Complaint"
                    findViewById<TextView>(R.id.txtLocationDetail)?.text = c.areaName ?: "-"
                    findViewById<TextView>(R.id.txtReportedBy)?.text = "Citizen: ${c.citizenId ?: "Citizen"}"
                    findViewById<TextView>(R.id.txtWorkerNameTop)?.text = "Worker: ${c.workerName ?: "-"}"
                    findViewById<TextView>(R.id.txtDescriptionDetail)?.text = c.description ?: ""
                    
                    // Display Worker Submission Proof (if available in Progress)
                    val proofSection = findViewById<android.view.View>(R.id.proofSection)
                    val ivProof = findViewById<ImageView>(R.id.ivProof)
                    val tvWorkerNotes = findViewById<TextView>(R.id.tvWorkerNotes)

                    if (!c.afterImageUrl.isNullOrBlank()) {
                        proofSection?.visibility = android.view.View.VISIBLE
                        ivProof?.load(resolveMediaUrl(c.afterImageUrl)) {
                            crossfade(true)
                            placeholder(R.drawable.ic_launcher_foreground)
                            error(R.drawable.ic_launcher_foreground)
                        }
                        tvWorkerNotes?.text = c.workerNotes ?: "Worker update uploaded."
                    } else {
                        proofSection?.visibility = android.view.View.GONE
                    }


                    // Update Timeline
                    updateTimeline(c)
                    
                    bindImages(c)
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun updateTimeline(c: ComplaintResponse) {
        val s = c.status?.uppercase() ?: "ASSIGNED"
        val green = android.graphics.Color.parseColor("#4CAF50")
        val blue = android.graphics.Color.parseColor("#2196F3")
        val orange = android.graphics.Color.parseColor("#FF9800")
        val gray = android.graphics.Color.parseColor("#E0E0E0")
        val inactive = android.graphics.Color.parseColor("#BDBDBD")

        // Registered (Step 1) - Always green
        findViewById<View>(R.id.dot1)?.backgroundTintList = android.content.res.ColorStateList.valueOf(green)
        findViewById<View>(R.id.line1)?.backgroundTintList = android.content.res.ColorStateList.valueOf(green)
        findViewById<TextView>(R.id.tvTimeRegistered)?.text = c.createdAt?.take(16)?.replace("T", " ") ?: "Today"

        // Assigned (Step 2)
        val isAssigned = s == "ASSIGNED" || s == "IN_PROGRESS" || s == "RESOLVED" || s == "VERIFIED" || s == "CLOSED"
        findViewById<View>(R.id.dot2)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (isAssigned) blue else gray)
        findViewById<View>(R.id.line2)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (isAssigned) blue else gray)
        findViewById<TextView>(R.id.tvStepAssigned)?.text = "Assigned to ${c.workerName ?: "Worker"}"
        findViewById<TextView>(R.id.tvTimeAssigned)?.text = c.createdAt?.take(10) ?: "Today"

        // In Progress (Step 3)
        val isInProgress = s == "IN_PROGRESS" || s == "RESOLVED" || s == "VERIFIED" || s == "CLOSED"
        findViewById<View>(R.id.dot3)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (isInProgress) orange else gray)
        findViewById<View>(R.id.line3)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (isInProgress) orange else gray)
        
        // Resolved (Step 4)
        val isResolved = s == "RESOLVED" || s == "VERIFIED" || s == "CLOSED"
        findViewById<View>(R.id.dot4)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (isResolved) green else gray)
    }

    private fun bindImages(c: ComplaintResponse) {
        val beforeUrls = collectBeforeUrls(c)
        val afterUrls = collectAfterUrls(c)

        val main = findViewById<ImageView?>(R.id.imgMain)
        val first = beforeUrls.firstOrNull() ?: afterUrls.firstOrNull()
        if (main != null) {
            if (!first.isNullOrBlank()) {
                main.load(resolveMediaUrl(first)) {
                    placeholder(R.drawable.ic_launcher_foreground)
                    error(R.drawable.ic_launcher_foreground)
                    crossfade(true)
                }
            } else {
                main.setImageResource(R.drawable.ic_launcher_foreground)
            }

            main.setOnClickListener {
                if (!first.isNullOrBlank()) {
                    showImagePopup(resolveMediaUrl(first))
                }
            }
        }

        val grid = findViewById<GridLayout?>(R.id.gridEvidence)
        if (grid != null) {
            for (i in 0 until grid.childCount) {
                val card = grid.getChildAt(i)
                val imageView = findInnerImageView(card)
                val url = beforeUrls.getOrNull(i)
                if (imageView != null) {
                    if (!url.isNullOrBlank()) {
                        card.visibility = View.VISIBLE
                        imageView.load(resolveMediaUrl(url)) {
                            placeholder(R.drawable.ic_launcher_foreground)
                            error(R.drawable.ic_launcher_foreground)
                            crossfade(true)
                        }
                        imageView.setOnClickListener {
                            showImagePopup(resolveMediaUrl(url))
                        }
                    } else {
                        card.visibility = View.GONE
                        imageView.setOnClickListener(null)
                    }
                }
            }
        }

        bindAfterImages(afterUrls)
    }

    private fun collectBeforeUrls(c: ComplaintResponse): List<String> {
        val urls = (c.beforeImageUrls ?: emptyList())
            .filter { !it.isNullOrBlank() }
            .toMutableList()

        if (urls.isEmpty() && !c.beforeImageUrl.isNullOrBlank()) {
            urls.add(c.beforeImageUrl)
        }

        return urls.distinct()
    }

    private fun collectAfterUrls(c: ComplaintResponse): List<String> {
        val urls = mutableListOf<String>()
        if (!c.afterImageUrl.isNullOrBlank()) {
            urls.add(c.afterImageUrl)
        }
        return urls.distinct()
    }

    private fun bindAfterImages(afterUrls: List<String>) {
        // Redundant as we now use the single premium proofSection card
    }


    private fun resolveMediaUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed

        val base = ApiClient.getCurrentBaseUrl()
        val noLeadingSlash = trimmed.removePrefix("/")
        return base + noLeadingSlash
    }

    private fun findInnerImageView(view: View): ImageView? {
        return when (view) {
            is ImageView -> view
            is ViewGroup -> {
                for (i in 0 until view.childCount) {
                    val found = findInnerImageView(view.getChildAt(i))
                    if (found != null) return found
                }
                null
            }
            else -> null
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
}
