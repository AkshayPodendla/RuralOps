package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.GridLayout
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

class VaoResolvedComplaintDetailActivity : AppCompatActivity() {

    private var complaintId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_resolved_complaint_details_in_vao)

        complaintId = intent.getStringExtra(VaoComplaintsListFragment.EXTRA_COMPLAINT_ID)

        findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener { finish() }

        loadDetails()
        findViewById<Button>(R.id.btnArchive)?.setOnClickListener {
            Toast.makeText(this, "Archived", Toast.LENGTH_SHORT).show()
            finish()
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
                    findViewById<TextView>(R.id.txtWorkerNameTop)?.text = "Resolved by: ${c.workerName ?: "-"}"
                    
                    // Display Worker Submission Proof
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
                        tvWorkerNotes?.text = c.workerNotes ?: "Task completed successfully."
                    } else {
                        proofSection?.visibility = android.view.View.GONE
                    }


                    // Update Timeline
                    findViewById<TextView>(R.id.tvStepAssigned)?.text = "Assigned to Worker (${c.workerName ?: "Worker"})"
                    findViewById<TextView>(R.id.tvTimeRegistered)?.text = c.createdAt ?: "Today"
                    findViewById<TextView>(R.id.tvTimeAssigned)?.text = c.createdAt ?: "Today"
                    findViewById<TextView>(R.id.tvTimeProgress)?.text = c.createdAt ?: "Today"
                    findViewById<TextView>(R.id.tvTimeResolved)?.text = c.createdAt ?: "Today"

                    bindImages(c)
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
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
                val all = (beforeUrls + afterUrls).distinct()
                if (all.isNotEmpty()) {
                    val intent = Intent(this, ComplaintImagesActivity::class.java).apply {
                        putStringArrayListExtra("imageUrls", ArrayList(all.map { resolveMediaUrl(it) }))
                    }
                    startActivity(intent)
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
                        card.visibility = android.view.View.VISIBLE
                        imageView.load(resolveMediaUrl(url)) {
                            placeholder(R.drawable.ic_launcher_foreground)
                            error(R.drawable.ic_launcher_foreground)
                            crossfade(true)
                        }
                        imageView.setOnClickListener {
                            val intent = Intent(this, ComplaintImagesActivity::class.java).apply {
                                putStringArrayListExtra("imageUrls", ArrayList(beforeUrls.map { resolveMediaUrl(it) }))
                            }
                            startActivity(intent)
                        }
                    } else {
                        card.visibility = android.view.View.GONE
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

    private fun findInnerImageView(view: android.view.View): ImageView? {
        return when (view) {
            is ImageView -> view
            is android.view.ViewGroup -> {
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
