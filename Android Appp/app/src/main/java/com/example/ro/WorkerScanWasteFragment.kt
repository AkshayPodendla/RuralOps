package com.example.ro

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.WorkerMlApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream

class WorkerScanWasteFragment : Fragment() {

    private lateinit var ivPreview: ImageView
    private lateinit var tvStatus: TextView
    private lateinit var tvConfidence: TextView
    private lateinit var tvAction: TextView
    private lateinit var statusDot: View

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchCamera()
            } else {
                Toast.makeText(requireContext(), "Camera permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val bitmap = result.data?.extras?.get("data") as? Bitmap
                bitmap?.let {
                    ivPreview.setImageBitmap(it)
                    scanCleanliness(it)
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_worker_scan_waste, container, false)

        ivPreview = view.findViewById(R.id.ivWorkerScanPreview)
        tvStatus = view.findViewById(R.id.tvWorkerScanStatus)
        tvConfidence = view.findViewById(R.id.tvWorkerScanConfidence)
        tvAction = view.findViewById(R.id.tvWorkerScanAction)
        statusDot = view.findViewById(R.id.workerScanStatusDot)

        view.findViewById<View>(R.id.btnWorkerCapture)?.setOnClickListener {
            checkCameraPermissionAndLaunch()
        }

        return view
    }

    private fun checkCameraPermissionAndLaunch() {
        val cameraPermission = android.Manifest.permission.CAMERA

        if (ContextCompat.checkSelfPermission(requireContext(), cameraPermission) == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(cameraPermission)
        }
    }

    private fun launchCamera() {
        cameraLauncher.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
    }

    private fun scanCleanliness(bitmap: Bitmap) {
        tvStatus.text = "Scanning..."
        tvConfidence.text = "Uploading image"
        tvAction.text = "Please wait while the clean/dirty model checks the area."
        Toast.makeText(requireContext(), "Checking cleanliness...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            try {
                val result = uploadToCleanlinessApi(bitmap)
                bindResult(result)
                Toast.makeText(requireContext(), "Scan complete!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                tvStatus.text = "Error"
                tvConfidence.text = "Unable to scan"
                tvAction.text = e.message ?: "Please try again with a clearer image."
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private suspend fun uploadToCleanlinessApi(bitmap: Bitmap): CleanlinessResult {
        val imageBytes = withContext(Dispatchers.Default) {
            ByteArrayOutputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                stream.toByteArray()
            }
        }
        val body = imageBytes.toRequestBody("image/jpeg".toMediaType())
        val imagePart = MultipartBody.Part.createFormData("file", "worker_scan.jpg", body)
        val response = WorkerMlApiClient.api.predictCleanliness(imagePart)

        if (!response.isSuccessful || response.body() == null) {
            val errorMessage = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                ?: "Clean/dirty scan failed"
            error(errorMessage)
        }

        val responseBody = response.body()!!
        val label = responseBody.predictionLabel() ?: error("No clean/dirty prediction returned")
        return CleanlinessResult(
            label = label,
            confidence = responseBody.confidenceValue()
        )
    }

    private fun bindResult(result: CleanlinessResult) {
        val normalized = result.label.trim().lowercase()
        val isDirty = normalized.contains("dirty") ||
            normalized.contains("unclean") ||
            normalized.contains("contaminated")
        val isClean = normalized.contains("clean") && !isDirty

        when {
            isDirty -> {
                tvStatus.text = "Dirty"
                tvAction.text = "Waste is still visible. Clean the area before marking the task complete."
                statusDot.setBackgroundColor(0xFFE53935.toInt())
            }
            isClean -> {
                tvStatus.text = "Clean"
                tvAction.text = "Area looks clean. You can proceed with the collection status update."
                statusDot.setBackgroundColor(0xFF2E7D32.toInt())
            }
            else -> {
                tvStatus.text = "Unknown"
                tvAction.text = "The model could not decide. Capture a clearer image and scan again."
                statusDot.setBackgroundColor(0xFFF9A825.toInt())
            }
        }

        tvConfidence.text = result.confidence?.let {
            "Confidence: ${(it * 100).toInt()}%"
        } ?: "Confidence: -"
    }

    private data class CleanlinessResult(
        val label: String,
        val confidence: Double?
    )
}
