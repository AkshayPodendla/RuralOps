package com.example.ro

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.ComplaintResponse
import com.example.ro.api.WorkerCompleteRequest
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.UUID

class WorkerTasksDetails : AppCompatActivity() {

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
    private var complaint: ComplaintResponse? = null
    private var selectedProofUri: Uri? = null
    private var cameraProofUri: Uri? = null

    private val cameraPermissionLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                openProofCamera()
            } else {
                toast("Camera permission denied")
            }
        }

    private val proofCameraLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                cameraProofUri?.let { bindSelectedProof(it) }
            }
        }

    private val proofGalleryLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
            uri?.let { bindSelectedProof(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_worker_tasks_details)

        complaintId = intent.getStringExtra(WorkerHomeFragment.EXTRA_COMPLAINT_ID)

        findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)?.setNavigationOnClickListener {
            finish()
        }

        findViewById<MaterialButton>(R.id.updateStatusBtn)?.setOnClickListener {
            val id = complaintId
            if (id.isNullOrBlank()) {
                toast("Missing complaint")
                return@setOnClickListener
            }
            startWork()
        }

        findViewById<View>(R.id.cameraProofBtn)?.setOnClickListener {
            checkCameraPermissionAndOpenProofCamera()
        }

        findViewById<View>(R.id.galleryProofBtn)?.setOnClickListener {
            proofGalleryLauncher.launch("image/*")
        }

        findViewById<MaterialButton>(R.id.submitUpdateBtn)?.setOnClickListener {
            submitResolvedUpdate()
        }

        loadComplaintDetails()
    }

    private fun loadComplaintDetails() {
        val id = complaintId
        val token = SessionManager(this).getAccessToken()
        if (id.isNullOrBlank() || token.isNullOrBlank()) return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getWorkerComplaintDetails(
                    authorization = "Bearer $token",
                    complaintId = id,
                )

                if (res.isSuccessful && res.body() != null) {
                    val c = res.body()!!
                    complaint = c

                    findViewById<TextView>(R.id.taskIdText)?.text = c.complaintId
                    findViewById<TextView>(R.id.taskTitleText)?.text = c.category ?: "Complaint"
                    findViewById<TextView>(R.id.locationText)?.text = c.areaName ?: "-"
                    findViewById<TextView>(R.id.reportedByName)?.text = c.citizenId ?: "Citizen"
                    findViewById<TextView>(R.id.reportedOnText)?.text = c.createdAt ?: ""
                    findViewById<TextView>(R.id.descriptionText)?.text = c.description ?: "-"

                    val workerName = c.workerName?.takeIf { it.isNotBlank() } ?: "-"
                    findViewById<TextView>(R.id.worker1)?.text = workerName
                    findViewById<TextView>(R.id.worker2)?.text = workerName
                    findViewById<TextView>(R.id.worker3)?.text = workerName

                    val priority = when (c.priority ?: 2) {
                        3 -> "High Priority"
                        1 -> "Low Priority"
                        else -> "Medium Priority"
                    }
                    findViewById<TextView>(R.id.priorityBadge)?.text = priority
                    findViewById<TextView>(R.id.status2)?.text = (c.status ?: "IN_PROGRESS").replace('_', ' ')
                    configureActionButtons(c.status)

                    val imageUrl = when {
                        !c.beforeImageUrls.isNullOrEmpty() -> c.beforeImageUrls.firstOrNull()
                        !c.beforeImageUrl.isNullOrBlank() -> c.beforeImageUrl
                        else -> null
                    }

                    val imageView = findViewById<ImageView>(R.id.taskImageView)
                    if (!imageUrl.isNullOrBlank()) {
                        imageView.load(imageUrl) {
                            placeholder(R.drawable.ic_user)
                            error(R.drawable.ic_user)
                            crossfade(true)
                        }
                        imageView.setOnClickListener {
                            showImagePopup(imageUrl)
                        }
                    } else {
                        imageView.setImageResource(R.drawable.ic_user)
                        imageView.setOnClickListener(null)
                    }

                    // Update Timeline Visuals
                    updateTimeline(c.status)
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun configureActionButtons(status: String?) {
        val normalized = status.orEmpty().uppercase()
        val startButton = findViewById<MaterialButton>(R.id.updateStatusBtn)
        val submitButton = findViewById<MaterialButton>(R.id.submitUpdateBtn)

        // Start Work button logic
        startButton?.text = if (normalized == "ASSIGNED") "Start Work" else "Work Started"
        startButton?.isEnabled = normalized == "ASSIGNED"
        startButton?.alpha = if (normalized == "ASSIGNED") 1.0f else 0.6f

        // Submit button logic
        val isCompleted = normalized == "RESOLVED" || normalized == "VERIFIED" || normalized == "CLOSED"
        submitButton?.text = if (isCompleted) "Completed ✓" else "Submit Complaint"
        submitButton?.isEnabled = !isCompleted && normalized == "IN_PROGRESS"
        submitButton?.alpha = if (submitButton?.isEnabled == true) 1.0f else 0.6f
    }

    private fun updateTimeline(status: String?) {
        val s = status.orEmpty().uppercase()
        val green = ContextCompat.getColor(this, R.color.portal_green)
        val gray = android.graphics.Color.parseColor("#D1D5DB")
        val black = android.graphics.Color.parseColor("#111827")
        val textGray = android.graphics.Color.parseColor("#9CA3AF")

        // Step 1: Registered (Always green)
        findViewById<View>(R.id.dot1)?.backgroundTintList = android.content.res.ColorStateList.valueOf(green)

        // Step 2: Work Started
        val step2Active = s == "IN_PROGRESS" || s == "RESOLVED" || s == "VERIFIED" || s == "CLOSED"
        findViewById<View>(R.id.line1)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (step2Active) green else gray)
        findViewById<View>(R.id.dot2)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (step2Active) green else gray)
        findViewById<TextView>(R.id.status2)?.setTextColor(if (step2Active) black else textGray)
        findViewById<TextView>(R.id.worker2)?.setTextColor(if (step2Active) textGray else textGray)

        // Step 3: Completed
        val step3Active = s == "RESOLVED" || s == "VERIFIED" || s == "CLOSED"
        findViewById<View>(R.id.line2)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (step3Active) green else gray)
        findViewById<View>(R.id.dot3)?.backgroundTintList = android.content.res.ColorStateList.valueOf(if (step3Active) green else gray)
        findViewById<TextView>(R.id.status3)?.setTextColor(if (step3Active) black else textGray)
        findViewById<TextView>(R.id.worker3)?.setTextColor(if (step3Active) textGray else textGray)
    }

    private fun startWork() {
        val id = complaintId
        val token = SessionManager(this).getAccessToken()
        if (id.isNullOrBlank() || token.isNullOrBlank()) return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.startWorkerComplaint("Bearer $token", id)
                if (res.isSuccessful) {
                    toast("Status updated to In Progress")
                    loadComplaintDetails()
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun checkCameraPermissionAndOpenProofCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openProofCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openProofCamera() {
        val file = File(cacheDir, "worker-proof-${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        cameraProofUri = uri
        proofCameraLauncher.launch(uri)
    }

    private fun bindSelectedProof(uri: Uri) {
        selectedProofUri = uri
        findViewById<ImageView>(R.id.proofPreview)?.apply {
            visibility = View.VISIBLE
            setImageURI(uri)
            setOnClickListener {
                showImagePopup(uri.toString())
            }
        }
    }

    private fun submitResolvedUpdate() {
        val id = complaintId
        val token = SessionManager(this).getAccessToken()
        val proofUri = selectedProofUri
        if (id.isNullOrBlank() || token.isNullOrBlank()) return
        if (proofUri == null) {
            toast("Upload proof image before submitting update")
            return
        }

        val notes = findViewById<android.widget.EditText>(R.id.noteInputInTask)
            ?.text
            ?.toString()
            ?.trim()
            .orEmpty()
        val workerId = SessionManager(this).getAccountId()
            ?: run {
                toast("Missing worker ID")
                return
            }

        val submitButton = findViewById<MaterialButton>(R.id.submitUpdateBtn)
        submitButton?.isEnabled = false
        submitButton?.text = "Submitting..."

        lifecycleScope.launch {
            try {
                val afterImageUrl = uploadProofImage(token, workerId, proofUri)
                val res = ApiClient.api.completeWorkerComplaint(
                    authorization = "Bearer $token",
                    complaintId = id,
                    request = WorkerCompleteRequest(
                        complaintId = id,
                        afterImageUrl = afterImageUrl,
                        workerNotes = notes.ifBlank { null }
                    )
                )

                if (res.isSuccessful) {
                    toast("Complaint marked as resolved")
                    loadComplaintDetails()
                    setResult(RESULT_OK)
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            } finally {
                submitButton?.isEnabled = true
                submitButton?.text = "Submit Complaint"
            }
        }
    }

    private suspend fun uploadProofImage(token: String, workerId: String, uri: Uri): String {
        val compressed = com.example.ro.api.ImageCompressor.compressImage(this, uri)
        
        val body = if (compressed != null && compressed.exists()) {
            compressed.asRequestBody("image/jpeg".toMediaType())
        } else {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Unable to read proof image")
            val mediaType = (contentResolver.getType(uri) ?: "image/jpeg").toMediaType()
            bytes.toRequestBody(mediaType)
        }
        
        val part = MultipartBody.Part.createFormData("file", compressed?.name ?: "worker-proof.jpg", body)
        val res = ApiClient.api.uploadWorkerAttachment("Bearer $token", part)

        if (!res.isSuccessful || res.body()?.url.isNullOrBlank()) {
            error(ApiErrorParser.message(res))
        }

        return res.body()!!.url!!
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}
