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

class VaoNewComplaintDetailActivity : AppCompatActivity() {

    private var complaintId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_new_complaint_detail_in_vao)

        complaintId = intent.getStringExtra(VaoComplaintsListFragment.EXTRA_COMPLAINT_ID)

        findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener { finish() }

        loadDetails()

        findViewById<Button>(R.id.btnAssign)?.setOnClickListener {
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

        findViewById<Button>(R.id.btnReassignPriority)?.setOnClickListener {
            val id = complaintId
            if (id.isNullOrBlank()) {
                toast("Missing complaint")
                return@setOnClickListener
            }
            showPriorityPicker(id)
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
                    findViewById<TextView>(R.id.txtReportedByDetail)?.text = "Reported by: ${c.citizenId ?: "Citizen"}"
                    findViewById<TextView>(R.id.txtTimeDetail)?.text = c.createdAt ?: ""
                    findViewById<TextView>(R.id.txtDescription)?.text = c.description ?: ""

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
        val urls = collectBeforeUrls(c)

        val main = findViewById<ImageView?>(R.id.imgMain)
        val first = urls.firstOrNull()
        if (main != null) {
            if (!first.isNullOrBlank()) {
                main.load(first) {
                    placeholder(R.drawable.ic_launcher_foreground)
                    error(R.drawable.ic_launcher_foreground)
                    crossfade(true)
                }
            } else {
                main.setImageResource(R.drawable.ic_launcher_foreground)
            }

            main.setOnClickListener {
                if (urls.isNotEmpty()) {
                    val intent = Intent(this, ComplaintImagesActivity::class.java).apply {
                        putStringArrayListExtra("imageUrls", ArrayList(urls))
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
                val url = urls.getOrNull(i)
                if (imageView != null) {
                    if (!url.isNullOrBlank()) {
                        imageView.load(url) {
                            placeholder(R.drawable.ic_launcher_foreground)
                            error(R.drawable.ic_launcher_foreground)
                            crossfade(true)
                        }
                        imageView.setOnClickListener {
                            val intent = Intent(this, ComplaintImagesActivity::class.java).apply {
                                putStringArrayListExtra("imageUrls", ArrayList(urls))
                            }
                            startActivity(intent)
                        }
                    } else {
                        imageView.setImageResource(R.drawable.ic_launcher_foreground)
                        imageView.setOnClickListener(null)
                    }
                }
            }
        }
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

    private fun showPriorityPicker(complaintId: String) {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            toast("Please login as VAO")
            return
        }

        val labels = arrayOf("1 - Lowest", "2 - Low", "3 - Medium", "4 - High", "5 - Highest")

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Set Priority")
            .setItems(labels) { _, which ->
                val priority = which + 1
                lifecycleScope.launch {
                    try {
                        val res = ApiClient.api.updateVaoComplaintPriority(
                            authorization = "Bearer $token",
                            complaintId = complaintId,
                            request = com.example.ro.api.RuralOpsApi.VaoPriorityUpdateRequest(priority)
                        )

                        if (res.isSuccessful) {
                            toast("Priority updated")
                            loadDetails()
                        } else {
                            toast(ApiErrorParser.message(res))
                        }
                    } catch (e: Exception) {
                        toast(e.message ?: "Network error")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
}
