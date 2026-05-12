package com.example.ro

import android.app.Activity
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.AreaResponse
import com.example.ro.api.CreateComplaintRequest
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import android.Manifest
import android.webkit.MimeTypeMap

class AddComplaintFragment : Fragment() {

    private lateinit var currentUploadView: FrameLayout
    private var currentUploadIndex: Int = 0

    private var areas: List<AreaResponse> = emptyList()
    private val selectedImageFiles: Array<File?> = arrayOfNulls(3)
    private val selectedImageMimeTypes: Array<String?> = arrayOfNulls(3)

    private var pendingCameraFile: File? = null
    private var pendingCameraUri: Uri? = null

    private val categoryOptions: List<Pair<String, String>> = listOf(
        "Garbage" to "GARBAGE",
        "Drainage" to "DRAINAGE",
        "Road Damage" to "ROAD_DAMAGE",
        "Street Light" to "STREET_LIGHT",
        "Water Supply" to "WATER_SUPPLY",
        "Public Health" to "PUBLIC_HEALTH",
        "Other" to "OTHER"
    )

    // Camera/Gallery Launchers
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                val mime = requireContext().contentResolver.getType(it)
                selectedImageMimeTypes[currentUploadIndex] = mime
                selectedImageFiles[currentUploadIndex] = copyUriToCache(it, mime)
                setPreviewImage(it)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), e.message ?: "Unable to select image", Toast.LENGTH_LONG).show()
            }
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(requireContext(), "Camera permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
        if (success) {
            val file = pendingCameraFile
            val uri = pendingCameraUri
            if (file != null && uri != null && file.exists()) {
                val compressed = com.example.ro.api.ImageCompressor.compressImage(requireContext(), uri)
                selectedImageFiles[currentUploadIndex] = compressed ?: file
                selectedImageMimeTypes[currentUploadIndex] = "image/jpeg"
                setPreviewImage(uri)
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_add_complaint, container, false)

        // 1. Setup Category Spinner (backend enum values)
        val spinner = view.findViewById<Spinner>(R.id.spinnerCategory)
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            categoryOptions.map { it.first }
        )
        spinner.adapter = adapter

        // 2. Priority Toggles (UI-only for now)
        val pLow = view.findViewById<TextView>(R.id.priorityLow)
        val pMed = view.findViewById<TextView>(R.id.priorityMedium)
        val pHigh = view.findViewById<TextView>(R.id.priorityHigh)

        val resetPriority = {
            pLow.setBackgroundResource(R.color.green_200)
            pMed.setBackgroundResource(R.color.orange_100)
            pHigh.setBackgroundResource(R.color.red_200)
        }

        pLow.setOnClickListener { resetPriority(); pLow.alpha = 1f; pMed.alpha = 0.6f; pHigh.alpha = 0.6f }
        pMed.setOnClickListener { resetPriority(); pLow.alpha = 0.6f; pMed.alpha = 1f; pHigh.alpha = 0.6f }
        pHigh.setOnClickListener { resetPriority(); pLow.alpha = 0.6f; pMed.alpha = 0.6f; pHigh.alpha = 1f }

        // 3. Upload Image Clicks
        val uploads = listOf(R.id.btnUpload1, R.id.btnUpload2, R.id.btnUpload3)
        uploads.forEachIndexed { index, id ->
            view.findViewById<FrameLayout>(id).setOnClickListener {
                currentUploadIndex = index
                currentUploadView = it as FrameLayout
                showImageDialog()
            }
        }

        // 4. Submit Logic
        val btnSubmit = view.findViewById<Button>(R.id.btnSubmit)
        btnSubmit.setOnClickListener {
            submitComplaint(view, btnSubmit)
        }

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fetchAreas(view)
    }

    private fun fetchAreas(view: View) {
        val token = SessionManager(requireContext()).getAccessToken() ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.api.getCitizenAreas("Bearer $token")
                if (!res.isSuccessful || res.body() == null) {
                    Toast.makeText(requireContext(), ApiErrorParser.message(res), Toast.LENGTH_LONG).show()
                    return@launch
                }

                areas = res.body()!!

                // Populate Area spinner with a placeholder
                val spinnerArea = view.findViewById<Spinner>(R.id.spinnerArea)
                val labels = listOf("Select area") + areas.map { it.name }
                val areaAdapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_dropdown_item,
                    labels
                )
                spinnerArea.adapter = areaAdapter

                if (areas.isEmpty()) {
                    Toast.makeText(
                        requireContext(),
                        "No areas found for your village. Ask VAO/Admin to add areas.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                (activity as? MainActivity)?.setGlobalLoading(false)
            } catch (e: Exception) {
                (activity as? MainActivity)?.setGlobalLoading(false)
                Toast.makeText(requireContext(), e.message ?: "Network error", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun submitComplaint(root: View, btnSubmit: Button) {
        val session = SessionManager(requireContext())
        val token = session.getAccessToken()
        if (token.isNullOrBlank()) {
            Toast.makeText(requireContext(), "Please login again", Toast.LENGTH_SHORT).show()
            return
        }

        val spinner = root.findViewById<Spinner>(R.id.spinnerCategory)
        val spinnerArea = root.findViewById<Spinner>(R.id.spinnerArea)
        val etDescription = root.findViewById<EditText>(R.id.etDescription)

        val description = etDescription.text.toString().trim()

        if (areas.isEmpty()) {
            Toast.makeText(requireContext(), "No areas available. Ask VAO/Admin to add areas.", Toast.LENGTH_LONG).show()
            return
        }
        if (description.isBlank()) {
            etDescription.error = "Description is required"
            return
        }

        val pos = spinnerArea.selectedItemPosition
        if (pos <= 0) {
            Toast.makeText(requireContext(), "Please select an area", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedArea = areas.getOrNull(pos - 1)
        if (selectedArea == null) {
            Toast.makeText(requireContext(), "Please select an area", Toast.LENGTH_SHORT).show()
            return
        }

        val enumCategory = categoryOptions.getOrNull(spinner.selectedItemPosition)?.second
            ?: "OTHER"

        val filesToUpload = selectedImageFiles.filterNotNull().filter { it.exists() }
        if (filesToUpload.isEmpty()) {
            Toast.makeText(requireContext(), "Please upload at least 1 photo", Toast.LENGTH_SHORT).show()
            return
        }

        btnSubmit.isEnabled = false
        (activity as? MainActivity)?.setGlobalLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // 1) Upload 1..3 images
                val uploadedUrls = mutableListOf<String>()
                for (i in 0..2) {
                    val file = selectedImageFiles.getOrNull(i) ?: continue
                    if (!file.exists()) continue

                    val mimeString = normalizeImageMimeType(selectedImageMimeTypes.getOrNull(i), file)
                    val mime = mimeString.toMediaTypeOrNull()
                    val body = file.asRequestBody(mime)
                    val part = MultipartBody.Part.createFormData("file", file.name, body)

                    val uploadRes = ApiClient.api.uploadCitizenComplaintFile("Bearer $token", part)
                    if (!uploadRes.isSuccessful || uploadRes.body()?.url.isNullOrBlank()) {
                        Toast.makeText(requireContext(), ApiErrorParser.message(uploadRes), Toast.LENGTH_LONG).show()
                        return@launch
                    }

                    uploadedUrls.add(uploadRes.body()!!.url!!)

                    if (uploadedUrls.size >= 3) break
                }

                if (uploadedUrls.isEmpty()) {
                    Toast.makeText(requireContext(), "Upload failed", Toast.LENGTH_LONG).show()
                    return@launch
                }

                // 2) Submit complaint
                val req = CreateComplaintRequest(
                    areaId = selectedArea.id,
                    category = enumCategory,
                    description = description,
                    beforeImageUrl = uploadedUrls.first(),
                    beforeImageUrls = uploadedUrls
                )

                val res = ApiClient.api.submitComplaint("Bearer $token", req)
                if (!res.isSuccessful) {
                    Toast.makeText(requireContext(), ApiErrorParser.message(res), Toast.LENGTH_LONG).show()
                    return@launch
                }

                Toast.makeText(requireContext(), "Complaint submitted", Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), e.message ?: "Network error", Toast.LENGTH_LONG).show()
            } finally {
                btnSubmit.isEnabled = true
                (activity as? MainActivity)?.setGlobalLoading(false)
            }
        }
    }

    private fun showImageDialog() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "Cancel")
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Upload Waste Photo")
        builder.setItems(options) { dialog, which ->
            when (which) {
                0 -> onTakePhotoClicked()
                1 -> galleryLauncher.launch("image/*")
                else -> dialog.dismiss()
            }
        }
        builder.show()
    }

    private fun onTakePhotoClicked() {
        val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val hasCameraApp = cameraIntent.resolveActivity(requireContext().packageManager) != null
        if (!hasCameraApp) {
            Toast.makeText(requireContext(), "No camera app found", Toast.LENGTH_SHORT).show()
            return
        }

        val granted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCameraCapture() {
        try {
            val file = File.createTempFile("complaint_cam_", ".jpg", requireContext().cacheDir)
            val uri = FileProvider.getUriForFile(
                requireContext(),
                BuildConfig.APPLICATION_ID + ".fileprovider",
                file
            )

            pendingCameraFile = file
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), e.message ?: "Unable to open camera", Toast.LENGTH_LONG).show()
        }
    }

    private fun setPreviewImage(uri: Uri) {
        val imageView = currentUploadView.getChildAt(0) as? ImageView
        imageView?.setImageURI(uri)
    }

    private fun copyUriToCache(uri: Uri, mimeType: String?): File {
        // Use our image compressor to significantly reduce file size and upload time
        val compressed = com.example.ro.api.ImageCompressor.compressImage(requireContext(), uri)
        if (compressed != null && compressed.exists()) {
            return compressed
        }
        
        // Fallback to raw copy if compression fails
        val ext = guessFileExtension(mimeType) ?: "jpg"
        val file = File.createTempFile("complaint_", ".${ext}", requireContext().cacheDir)
        requireContext().contentResolver.openInputStream(uri).use { input ->
            file.outputStream().use { output ->
                if (input != null) {
                    input.copyTo(output)
                } else {
                    throw IllegalStateException("Unable to read selected image")
                }
            }
        }
        return file
    }

    private fun guessFileExtension(mimeType: String?): String? {
        if (mimeType.isNullOrBlank()) return null
        val normalized = mimeType.trim().lowercase()
        if (!normalized.startsWith("image/")) return null

        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(normalized)
        return when {
            !ext.isNullOrBlank() -> ext
            normalized == "image/jpeg" -> "jpg"
            normalized == "image/png" -> "png"
            normalized == "image/webp" -> "webp"
            else -> null
        }
    }

    private fun normalizeImageMimeType(mimeType: String?, file: File): String {
        val fromFile = when (file.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            "jpg", "jpeg" -> "image/jpeg"
            else -> null
        }

        val candidate = mimeType?.trim()?.lowercase()

        return when {
            candidate.isNullOrBlank() -> fromFile ?: "image/jpeg"
            candidate == "*/*" -> fromFile ?: "image/jpeg"
            candidate.endsWith("/*") -> fromFile ?: "image/jpeg" // e.g. image/*
            else -> candidate
        }
    }
}
