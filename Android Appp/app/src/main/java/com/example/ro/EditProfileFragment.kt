package com.example.ro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.CitizenProfileRequest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import android.webkit.MimeTypeMap
import coil.load
import java.io.File
import kotlinx.coroutines.launch

class EditProfileFragment : Fragment() {

    // UI Elements
    private lateinit var etName: EditText
    private lateinit var etGender: EditText
    private lateinit var etFatherName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPhone: EditText
    private lateinit var etLocation: EditText
    private lateinit var btnSave: Button
    private lateinit var ivProfile: ImageView
    private lateinit var uploadBtn: ImageView

    private var selectedPhotoFile: File? = null
    private var selectedPhotoMimeType: String? = null
    private var existingProfilePhotoUrl: String? = null

    private var pendingCameraFile: File? = null
    private var pendingCameraUri: Uri? = null

    // Launcher for Gallery Picker
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val mime = requireContext().contentResolver.getType(it)
            val file = copyUriToCache(it, mime)
            selectedPhotoMimeType = normalizeImageMimeType(mime, file)
            selectedPhotoFile = file

            ivProfile.setImageURI(it)
        }
    }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok: Boolean ->
        if (!ok) return@registerForActivityResult

        val file = pendingCameraFile
        val uri = pendingCameraUri
        if (file != null && uri != null) {
            selectedPhotoFile = file
            selectedPhotoMimeType = "image/jpeg"
            ivProfile.setImageURI(uri)
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(requireContext(), "Camera permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_edit_profile, container, false)

        initViews(view)

        // Email/phone come from account; profile endpoints don't update them.
        etEmail.isEnabled = false
        etPhone.isEnabled = false

        uploadBtn.setOnClickListener { showImagePickerOptions() }
        btnSave.setOnClickListener { handleSaveAction() }

        loadFromBackend()

        return view
    }

    private fun initViews(view: View) {
        etName = view.findViewById(R.id.etName)
        etGender = view.findViewById(R.id.etGender)
        etFatherName = view.findViewById(R.id.etFatherName)
        etEmail = view.findViewById(R.id.etEmail)
        etPhone = view.findViewById(R.id.etPhone)
        etLocation = view.findViewById(R.id.etLocation)
        btnSave = view.findViewById(R.id.btnSaveChanges)
        ivProfile = view.findViewById(R.id.ivEditProfilePic)
        uploadBtn = view.findViewById(R.id.uploadImage)
    }

    private fun loadFromBackend() {
        val session = SessionManager(requireContext())
        val token = session.getAccessToken()
        if (token.isNullOrBlank()) return

        // Pre-fill name from cached greeting (fast).
        session.getCitizenName()?.let { etName.setText(it) }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.api.getCitizenProfile("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val p = res.body()!!

                    val name = listOfNotNull(p.firstName, p.lastName)
                        .joinToString(" ")
                        .trim()

                    if (name.isNotBlank()) etName.setText(name)
                    etGender.setText(p.gender.orEmpty())
                    etFatherName.setText(p.fatherName.orEmpty())

                    etEmail.setText(p.email ?: session.getEmail().orEmpty())
                    etPhone.setText(p.phoneNumber ?: session.getPhone().orEmpty())
                    etLocation.setText(p.street.orEmpty())

                    existingProfilePhotoUrl = p.profilePhotoUrl
                    if (selectedPhotoFile == null && !p.profilePhotoUrl.isNullOrBlank()) {
                        ivProfile.load(p.profilePhotoUrl) {
                            crossfade(true)
                            placeholder(R.drawable.ic_user)
                            error(R.drawable.ic_user)
                        }
                    }
                } else {
                    // Profile not created yet (404), fallback to SessionManager details
                    etEmail.setText(session.getEmail().orEmpty())
                    etPhone.setText(session.getPhone().orEmpty())
                    
                    // Optional: allow user to input if completely missing
                    etEmail.isEnabled = true
                    etPhone.isEnabled = true
                }
            } catch (_: Exception) {
            } finally {
                (activity as? MainActivity)?.setGlobalLoading(false)
            }
        }
    }

    private fun showImagePickerOptions() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "Cancel")
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Update Profile Picture")
        builder.setItems(options) { dialog, which ->
            when (which) {
                0 -> openCamera()
                1 -> openGallery()
                else -> dialog.dismiss()
            }
        }
        builder.show()
    }

    private fun openGallery() {
        galleryLauncher.launch("image/*")
    }

    private fun openCamera() {
        cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
    }

    private fun launchCameraCapture() {
        try {
            val file = File.createTempFile("profile_cam_", ".jpg", requireContext().cacheDir)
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

    private fun handleSaveAction() {
        val fullName = etName.text.toString().trim()
        val gender = etGender.text.toString().trim()
        val fatherName = etFatherName.text.toString().trim()
        val street = etLocation.text.toString().trim().ifBlank { null }

        if (fullName.isBlank()) {
            etName.error = "Name cannot be empty"
            return
        }
        if (gender.isBlank()) {
            etGender.error = "Gender is required"
            return
        }
        if (fatherName.isBlank()) {
            etFatherName.error = "Father name is required"
            return
        }

        val (firstName, lastName) = splitName(fullName)

        val session = SessionManager(requireContext())
        val token = session.getAccessToken()
        if (token.isNullOrBlank()) {
            Toast.makeText(requireContext(), "Please login again", Toast.LENGTH_SHORT).show()
            return
        }

        btnSave.isEnabled = false
        (activity as? MainActivity)?.setGlobalLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            var photoUrlToSave: String? = existingProfilePhotoUrl

            try {
                if (selectedPhotoFile == null && photoUrlToSave == null) {
                    // Best-effort: preserve current server-side photo URL if the user didn't change it.
                    val current = ApiClient.api.getCitizenProfile("Bearer $token")
                    if (current.isSuccessful && current.body() != null) {
                        photoUrlToSave = current.body()!!.profilePhotoUrl
                        existingProfilePhotoUrl = photoUrlToSave
                    }
                }

                val photoFile = selectedPhotoFile
                if (photoFile != null) {
                    val mime = normalizeImageMimeType(selectedPhotoMimeType, photoFile)
                    val body = photoFile.asRequestBody(mime.toMediaTypeOrNull())
                    val part = MultipartBody.Part.createFormData("file", photoFile.name, body)

                    val uploadRes = ApiClient.api.uploadCitizenProfilePhoto("Bearer $token", part)
                    if (!uploadRes.isSuccessful || uploadRes.body() == null) {
                        Toast.makeText(requireContext(), ApiErrorParser.message(uploadRes), Toast.LENGTH_LONG).show()
                        return@launch
                    }

                    val uploadedUrl = uploadRes.body()!!.url
                    if (uploadedUrl.isNullOrBlank()) {
                        Toast.makeText(requireContext(), "Upload failed: missing URL", Toast.LENGTH_LONG).show()
                        return@launch
                    }

                    photoUrlToSave = uploadedUrl
                    existingProfilePhotoUrl = uploadedUrl
                }

                val req = CitizenProfileRequest(
            firstName = firstName,
            lastName = lastName,
            gender = gender,
            fatherName = fatherName,
            motherName = null,
            dateOfBirth = null,
            age = null,
            houseNumber = null,
            street = street,
            pincode = null,
            profilePhotoUrl = photoUrlToSave
        )

                // Prefer update, fallback to create if profile doesn't exist.
                val updateRes = ApiClient.api.updateCitizenProfile("Bearer $token", req)
                val ok = if (updateRes.isSuccessful) {
                    true
                } else if (updateRes.code() == 404) {
                    val createRes = ApiClient.api.createCitizenProfile("Bearer $token", req)
                    createRes.isSuccessful
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.message(updateRes), Toast.LENGTH_LONG).show()
                    false
                }

                if (ok) {
                    session.saveCitizenName(fullName)
                    (activity as? MainActivity)?.refreshDrawerHeader()
                    Toast.makeText(requireContext(), "Profile updated", Toast.LENGTH_SHORT).show()
                    parentFragmentManager.popBackStack()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), e.message ?: "Network error", Toast.LENGTH_LONG).show()
            } finally {
                btnSave.isEnabled = true
                (activity as? MainActivity)?.setGlobalLoading(false)
            }
        }
    }

    private fun copyUriToCache(uri: Uri, mimeType: String?): File {
        val ext = guessFileExtension(mimeType) ?: "jpg"
        val file = File.createTempFile("profile_", ".${ext}", requireContext().cacheDir)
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
            candidate.endsWith("/*") -> fromFile ?: "image/jpeg"
            else -> candidate
        }
    }

    private fun splitName(fullName: String): Pair<String, String?> {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "User" to null
        if (parts.size == 1) return parts[0] to null
        return parts[0] to parts.drop(1).joinToString(" ")
    }
}
