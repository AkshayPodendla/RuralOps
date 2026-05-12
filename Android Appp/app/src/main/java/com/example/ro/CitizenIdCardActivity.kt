package com.example.ro

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.ro.api.ApiClient
import kotlinx.coroutines.launch
import java.io.OutputStream

class CitizenIdCardActivity : AppCompatActivity() {

    private var isFront = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_citizen_id_card)

        findViewById<ImageView>(R.id.btnCardBack).setOnClickListener { finish() }

        val cardContainer = findViewById<View>(R.id.cardContainer)
        val front = findViewById<View>(R.id.cardFront)
        val back = findViewById<View>(R.id.cardBack)

        // Improve 3D feel
        val scale = resources.displayMetrics.density
        cardContainer.cameraDistance = 8000 * scale

        cardContainer.setOnClickListener {
            flip(cardContainer, front, back)
        }

        loadCardData(front, back)

        findViewById<View>(R.id.btnDownloadCard).setOnClickListener {
            downloadCard()
        }
    }

    private fun loadCardData(front: View, back: View) {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            toast("Please login again")
            finish()
            return
        }

        lifecycleScope.launch {
            try {
                val dashRes = ApiClient.api.getCitizenDashboard("Bearer $token")
                val profRes = ApiClient.api.getCitizenProfile("Bearer $token")

                val dashboard = dashRes.body()
                val profile = profRes.body()

                val citizenId = dashboard?.citizenId ?: profile?.citizenId
                val name = dashboard?.citizenName
                    ?: listOfNotNull(profile?.firstName, profile?.lastName).joinToString(" ").trim()
                val village = dashboard?.villageName ?: profile?.villageName
                val photoUrl = dashboard?.profilePhoto ?: profile?.profilePhotoUrl
                val profileCompleted = dashboard?.profileCompleted ?: profile?.profileCompleted ?: false
                val dob = profile?.dateOfBirth

                // Front
                front.findViewById<TextView>(R.id.tvCardCitizenName).text = (name ?: "Citizen").uppercase()
                front.findViewById<TextView>(R.id.tvCardDob).text = formatDob(dob)
                front.findViewById<TextView>(R.id.tvCardVillage).text = village ?: "-"
                front.findViewById<TextView>(R.id.tvCardValid).text = expiryMmYyyy(5)
                front.findViewById<TextView>(R.id.tvCardCitizenId).text = formatIdBlocks(citizenId)
                front.findViewById<TextView>(R.id.tvCardStatus).text = if (profileCompleted) "ACTIVE" else "PENDING"

                val resolvedUrl = photoUrl?.let { resolveMediaUrl(it) }
                front.findViewById<ImageView>(R.id.ivCardPhoto).load(resolvedUrl) {
                    crossfade(true)
                    placeholder(R.drawable.ic_user)
                    error(R.drawable.ic_user)
                }

                // Back
                back.findViewById<TextView>(R.id.tvCardBackCitizenId).text = citizenId ?: "-"
                back.findViewById<TextView>(R.id.tvCardBackName).text = name ?: "-"
                back.findViewById<TextView>(R.id.tvCardBackVillage).text = village ?: "-"
                back.findViewById<TextView>(R.id.tvCardBackIssued).text = issueMmYyyy()
                back.findViewById<TextView>(R.id.tvCardBackStatus).text = if (profileCompleted) "ACTIVE & VERIFIED" else "PENDING VERIFICATION"
                back.findViewById<ImageView>(R.id.ivCardSeal).setImageResource(R.drawable.ruralops_logo)

            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh card data whenever the activity resumes (after profile edits)
        val front = findViewById<View>(R.id.cardFront)
        val back = findViewById<View>(R.id.cardBack)
        if (front != null && back != null) {
            loadCardData(front, back)
        }
    }

    private fun flip(container: View, front: View, back: View) {
        container.animate()
            .rotationY(90f)
            .setDuration(140)
            .withEndAction {
                isFront = !isFront
                if (isFront) {
                    back.visibility = View.GONE
                    front.visibility = View.VISIBLE
                } else {
                    front.visibility = View.GONE
                    back.visibility = View.VISIBLE
                }
                container.rotationY = -90f
                container.animate()
                    .rotationY(0f)
                    .setDuration(140)
                    .start()
            }
            .start()
    }

    private fun issueMmYyyy(): String {
        val now = java.util.Calendar.getInstance()
        val mm = String.format("%02d", now.get(java.util.Calendar.MONTH) + 1)
        val yyyy = now.get(java.util.Calendar.YEAR)
        return "$mm/$yyyy"
    }

    private fun expiryMmYyyy(years: Int): String {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.YEAR, years)
        val mm = String.format("%02d", cal.get(java.util.Calendar.MONTH) + 1)
        val yyyy = cal.get(java.util.Calendar.YEAR)
        return "$mm/$yyyy"
    }

    private fun formatDob(raw: String?): String {
        if (raw.isNullOrBlank()) return "-- / -- / ----"
        // Backend may return yyyy-MM-dd
        return if (raw.contains("-")) {
            val parts = raw.split("-")
            val yyyy = parts.getOrNull(0)
            val mm = parts.getOrNull(1)
            val dd = parts.getOrNull(2)
            if (!yyyy.isNullOrBlank() && !mm.isNullOrBlank() && !dd.isNullOrBlank()) {
                "$dd/$mm/$yyyy"
            } else raw
        } else raw
    }

    private fun formatIdBlocks(raw: String?): String {
        if (raw.isNullOrBlank()) return "—"
        val normalized = raw.replace(Regex("[^A-Za-z0-9]"), "").uppercase()
        return normalized.chunked(4).joinToString("  ").ifBlank { raw }
    }

    private fun resolveMediaUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
        val base = ApiClient.getCurrentBaseUrl()
        val noLeadingSlash = trimmed.removePrefix("/")
        return base + noLeadingSlash
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun downloadCard() {
        val card = findViewById<View>(R.id.cardContainer)
        val bitmap = Bitmap.createBitmap(card.width, card.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        card.draw(canvas)

        val filename = "Citizen_ID_${System.currentTimeMillis()}.jpg"
        var fos: OutputStream? = null

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentResolver?.also { resolver ->
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpg")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/RuralOps")
                    }
                    val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    fos = imageUri?.let { resolver.openOutputStream(it) }
                }
            } else {
                val imagesDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DCIM).toString()
                val image = java.io.File(imagesDir, filename)
                fos = java.io.FileOutputStream(image)
            }

            fos?.use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)
                toast("ID Card exported to Gallery")
            }
        } catch (e: Exception) {
            toast("Error saving ID card: ${e.message}")
        }
    }
}
