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

class VaoIdCardActivity : AppCompatActivity() {

    private var isFront = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vao_id_card)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val cardContainer = findViewById<View>(R.id.cardContainer)
        val front = findViewById<View>(R.id.cardFront)
        val back = findViewById<View>(R.id.cardBack)

        // Improve 3D feel
        val scale = resources.displayMetrics.density
        cardContainer.cameraDistance = 8000 * scale

        cardContainer.setOnClickListener {
            flip(cardContainer, front, back)
        }

        loadVaoData(front, back)

        findViewById<View>(R.id.btnDownload).setOnClickListener {
            downloadCard()
        }
    }

    private fun loadVaoData(front: View, back: View) {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getVaoProfile("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val p = res.body()!!
                    
                    // Front
                    front.findViewById<TextView>(R.id.tvVaoName).text = p.fullName?.uppercase() ?: "VAO"
                    front.findViewById<TextView>(R.id.tvVaoId).text = p.vaoId ?: "N/A"
                    front.findViewById<TextView>(R.id.tvVaoVillage).text = p.villageName ?: "N/A"
                    front.findViewById<TextView>(R.id.tvVaoArea).text = "Panchayat Division"

                    if (!p.profilePhotoUrl.isNullOrBlank()) {
                        val photoUrl = resolveMediaUrl(p.profilePhotoUrl)
                        front.findViewById<ImageView>(R.id.ivVaoPhoto).load(photoUrl) {
                            crossfade(true)
                            placeholder(R.drawable.ic_user)
                            error(R.drawable.ic_user)
                        }
                    }

                    // Back
                    back.findViewById<TextView>(R.id.tvCardBackVaoId).text = p.vaoId ?: "-"
                    back.findViewById<TextView>(R.id.tvCardBackVaoName).text = p.fullName ?: "-"
                    back.findViewById<TextView>(R.id.tvCardBackVaoQual).text = p.qualification ?: "-"
                    back.findViewById<TextView>(R.id.tvCardBackVaoVillage).text = p.villageName ?: "-"
                    back.findViewById<TextView>(R.id.tvCardBackVaoIssued).text = getCurrentDateMmYyyy()
                    back.findViewById<TextView>(R.id.tvCardBackVaoOffice).text = p.officeAddress ?: "-"
                }
            } catch (e: Exception) {
                Toast.makeText(this@VaoIdCardActivity, "Failed to load ID details", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun flip(container: View, front: View, back: View) {
        container.animate()
            .rotationY(90f)
            .setDuration(150)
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
                    .setDuration(150)
                    .start()
            }
            .start()
    }

    private fun getCurrentDateMmYyyy(): String {
        val now = java.util.Calendar.getInstance()
        val mm = String.format("%02d", now.get(java.util.Calendar.MONTH) + 1)
        val yyyy = now.get(java.util.Calendar.YEAR)
        return "$mm/$yyyy"
    }

    private fun resolveMediaUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
        val base = ApiClient.getCurrentBaseUrl()
        val noLeadingSlash = trimmed.removePrefix("/")
        return base + noLeadingSlash
    }

    private fun downloadCard() {
        val card = findViewById<View>(R.id.cardContainer)
        val bitmap = Bitmap.createBitmap(card.width, card.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        card.draw(canvas)

        val filename = "VAO_ID_${System.currentTimeMillis()}.jpg"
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
                Toast.makeText(this, "ID Card downloaded to Gallery", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error saving ID card: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
