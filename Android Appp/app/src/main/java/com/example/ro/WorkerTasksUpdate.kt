package com.example.ro

import android.os.Bundle
import android.widget.EditText
import android.widget.RadioButton
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.ComplaintResponse
import com.example.ro.api.WorkerCompleteRequest
import kotlinx.coroutines.launch
import coil.load
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody

class WorkerTasksUpdate : AppCompatActivity() {

    private var complaintId: String? = null
    private var complaint: ComplaintResponse? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_worker_tasks_update)

        complaintId = intent.getStringExtra(WorkerHomeFragment.EXTRA_COMPLAINT_ID)

        findViewById<android.widget.ImageView>(R.id.backButton)?.setOnClickListener {
            finish()
        }

        findViewById<android.widget.Button>(R.id.submitBtn)?.setOnClickListener {
            updateStatus()
        }

        findViewById<android.view.View>(R.id.uploadCard)?.setOnClickListener {
            showImageDialog()
        }

        loadComplaint()
    }

    private var selectedImageFile: java.io.File? = null
    private val galleryLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri: android.net.Uri? ->
        uri?.let { handleSelectedUri(it) }
    }

    private val cameraLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.TakePicture()) { success: Boolean ->
        if (success) {
            pendingCameraFile?.let { 
                val uri = android.net.Uri.fromFile(it)
                val compressed = com.example.ro.api.ImageCompressor.compressImage(this, uri)
                if (compressed != null && compressed.exists()) {
                    pendingCameraFile = compressed
                }
                setPreviewImage(uri) 
            }
        }
    }

    private var pendingCameraFile: java.io.File? = null

    private fun showImageDialog() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "Cancel")
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Upload Proof")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> launchCamera()
                    1 -> galleryLauncher.launch("image/*")
                    else -> dialog.dismiss()
                }
            }
            .show()
    }

    private fun launchCamera() {
        val file = java.io.File.createTempFile("proof_", ".jpg", cacheDir)
        pendingCameraFile = file
        val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        cameraLauncher.launch(uri)
    }

    private fun handleSelectedUri(uri: android.net.Uri) {
        val compressed = com.example.ro.api.ImageCompressor.compressImage(this, uri)
        if (compressed != null && compressed.exists()) {
            selectedImageFile = compressed
        } else {
            val file = java.io.File.createTempFile("proof_gal_", ".jpg", cacheDir)
            contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            selectedImageFile = file
        }
        setPreviewImage(uri)
    }

    private fun setPreviewImage(uri: android.net.Uri) {
        findViewById<android.widget.ImageView>(R.id.ivProofPreview)?.let { iv ->
            iv.visibility = android.view.View.VISIBLE
            iv.load(uri)
        }
    }

    private fun loadComplaint() {
        val id = complaintId
        val token = SessionManager(this).getAccessToken()
        if (id.isNullOrBlank() || token.isNullOrBlank()) return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getWorkerComplaintDetails(
                    authorization = "Bearer $token",
                    complaintId = id,
                )
                if (res.isSuccessful) {
                    complaint = res.body()
                }
            } catch (_: Exception) {
                // ignore prefill errors
            }
        }
    }

    private fun updateStatus() {
        val id = complaintId
        val token = SessionManager(this).getAccessToken()
        if (id.isNullOrBlank() || token.isNullOrBlank()) return

        val notes = findViewById<EditText>(R.id.noteInput)?.text?.toString()?.trim().orEmpty()
        val assigned = findViewById<RadioButton>(R.id.radiAssigned)?.isChecked == true
        val inProgress = findViewById<RadioButton>(R.id.radioInProgress)?.isChecked == true
        val resolved = findViewById<RadioButton>(R.id.radioResolved)?.isChecked == true

        lifecycleScope.launch {
            try {
                when {
                    assigned || inProgress -> {
                        val res = ApiClient.api.startWorkerComplaint(
                            authorization = "Bearer $token",
                            complaintId = id,
                        )
                        if (res.isSuccessful) {
                            toast("Status updated to In Progress")
                            finish()
                        } else {
                            toast(ApiErrorParser.message(res))
                        }
                    }

                    resolved -> {
                        val tokenStr = SessionManager(this@WorkerTasksUpdate).getAccessToken()
                        val file = selectedImageFile ?: pendingCameraFile
                        
                        var uploadedUrl: String? = complaint?.afterImageUrl

                        if (file != null && file.exists()) {
                            val body = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                            val part = MultipartBody.Part.createFormData("file", file.name, body)
                            val uploadRes = ApiClient.api.uploadWorkerAttachment(
                                "Bearer $tokenStr", 
                                part
                            )
                            if (uploadRes.isSuccessful) {
                                uploadedUrl = uploadRes.body()?.url
                            }
                        }

                        if (uploadedUrl.isNullOrBlank()) {
                            toast("Proof photo is required for resolution")
                            return@launch
                        }

                        val res = ApiClient.api.completeWorkerComplaint(
                            authorization = "Bearer $token",
                            complaintId = id,
                            request = WorkerCompleteRequest(
                                complaintId = id,
                                afterImageUrl = uploadedUrl,
                                workerNotes = notes.ifBlank { null },
                            ),
                        )
                        if (res.isSuccessful) {
                            toast("Complaint marked as resolved")
                            finish()
                        } else {
                            toast(ApiErrorParser.message(res))
                        }
                    }

                    else -> toast("Select a status")
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}