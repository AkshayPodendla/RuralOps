package com.example.ro

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.ro.api.ApiClient
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class WorkerIdCardActivity : AppCompatActivity() {

    private var isFront = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_worker_id_card)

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

        findViewById<MaterialButton>(R.id.btnDownloadCard)?.setOnClickListener {
            downloadCard()
        }

        loadCardData(front, back)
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
                val res = ApiClient.api.getWorkerProfile("Bearer $token")

                if (res.isSuccessful && res.body() != null) {
                    val p = res.body()!!
                    val name = listOfNotNull(p.firstName, p.lastName).joinToString(" ").trim().ifBlank { "Worker" }
                    
                    // Front
                    front.findViewById<TextView>(R.id.tvCardWorkerName).text = name.uppercase()
                    front.findViewById<TextView>(R.id.tvCardRole).text = p.workerType?.replace("_", " ")?.lowercase()?.capitalize() ?: "Field Worker"
                    front.findViewById<TextView>(R.id.tvCardArea).text = p.areaName ?: "-"
                    front.findViewById<TextView>(R.id.tvCardJoined).text = "05/2024"
                    front.findViewById<TextView>(R.id.tvCardWorkerId).text = p.workerId ?: "-"
                    front.findViewById<TextView>(R.id.tvCardStatus).text = "ACTIVE"

                    val photoView = front.findViewById<ImageView>(R.id.ivCardPhoto)
                    if (!p.profilePhotoUrl.isNullOrBlank()) {
                        val resolvedUrl = resolveMediaUrl(p.profilePhotoUrl)
                        photoView.load(resolvedUrl) {
                            crossfade(true)
                            placeholder(R.drawable.ic_user)
                            error(R.drawable.ic_user)
                        }
                    } else {
                        photoView.setImageResource(R.drawable.ic_user)
                    }

                    // Back
                    back.findViewById<TextView>(R.id.tvCardBackWorkerId).text = p.workerId ?: "-"
                    back.findViewById<TextView>(R.id.tvCardBackWorkerName).text = name
                    back.findViewById<TextView>(R.id.tvCardBackWorkerDept).text = "Operations"
                    back.findViewById<TextView>(R.id.tvCardBackStatus).text = "VERIFIED"
                } else {
                    toast("Failed to load profile")
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun downloadCard() {
        val container = findViewById<View>(R.id.cardContainer) ?: return
        
        // Ensure the card is showing front when capturing
        if (!isFront) {
            toast("Please flip to front to download")
            return
        }

        try {
            val bitmap = Bitmap.createBitmap(container.width, container.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            container.draw(canvas)

            val resolver = contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "WorkerID_${System.currentTimeMillis()}.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/RuralOps")
            }

            val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (imageUri != null) {
                resolver.openOutputStream(imageUri).use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it!!)
                }
                toast("Identity Card saved to Gallery")
            } else {
                toast("Failed to save image")
            }
        } catch (e: Exception) {
            toast("Download failed: ${e.message}")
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
}
