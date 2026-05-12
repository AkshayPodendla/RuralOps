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
import com.example.ro.ml.WasteClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ClassifyFragment : Fragment() {

    private lateinit var ivPreview: ImageView
    private lateinit var tvResult: TextView
    private lateinit var tvConfidence: TextView
    private var wasteClassifier: WasteClassifier? = null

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
                    classifyWasteType(it)
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_classify, container, false)

        ivPreview = view.findViewById(R.id.ivPreview)
        tvResult = view.findViewById(R.id.tvResult)
        tvConfidence = view.findViewById(R.id.tvConfidence)

        view.findViewById<ImageView>(R.id.btnCamera).setOnClickListener {
            checkCameraPermissionAndLaunch()
        }

        setupCategoryItems(view)

        return view
    }

    override fun onDestroyView() {
        wasteClassifier?.close()
        wasteClassifier = null
        super.onDestroyView()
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

    private fun setupCategoryItems(view: View) {
        updateItem(view.findViewById(R.id.catPlastic), "Plastic", R.drawable.ic_trash)
        updateItem(view.findViewById(R.id.catPaper), "Paper", R.drawable.ic_file_text)
        updateItem(view.findViewById(R.id.catMetal), "Metal", R.drawable.ic_archive)
        updateItem(view.findViewById(R.id.catGlass), "Glass", R.drawable.ic_glass)
    }

    private fun updateItem(v: View, title: String, icon: Int) {
        v.findViewById<TextView>(R.id.catTitle).text = title
        v.findViewById<ImageView>(R.id.catIcon).setImageResource(icon)
    }

    private fun classifyWasteType(bitmap: Bitmap) {
        Toast.makeText(requireContext(), "Analyzing image...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            try {
                val classifier = wasteClassifier ?: WasteClassifier(requireContext()).also {
                    wasteClassifier = it
                }
                val prediction = withContext(Dispatchers.Default) {
                    classifier.classify(bitmap)
                }
                val confidencePercent = (prediction.confidence * 100).toInt()
                val (displayText, disposalTip) = mapWasteTypeToDisplay(prediction.label)

                tvResult.text = displayText
                tvConfidence.text = "Confidence: $confidencePercent%"
                view?.findViewById<TextView>(R.id.tvDisposalTip)?.apply {
                    text = disposalTip
                    visibility = View.VISIBLE
                }

                Toast.makeText(requireContext(), "Classification complete!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_LONG).show()
                tvResult.text = "Error"
                tvConfidence.text = e.message ?: "Classification error"
            }
        }
    }

    private fun mapWasteTypeToDisplay(wasteType: String): Pair<String, String> {
        if (wasteType.isBlank()) {
            return "Unknown" to "Unable to classify. Please try again with a clearer image."
        }

        return when (wasteType.lowercase()) {
            "plastic" -> "Plastic" to "Please dispose in the Blue Bin"
            "paper" -> "Paper" to "Please dispose in the Yellow Bin"
            "metal" -> "Metal" to "Please dispose in the Gray Bin"
            "glass" -> "Glass" to "Please dispose in the Clear Bin"
            "organic" -> "Organic" to "Please dispose in the Green Bin"
            "mixed" -> "Mixed Waste" to "Separate items and dispose accordingly"
            "dirty" -> "Dirty/Contaminated" to "Dispose in general waste. Handle with care."
            "cardboard" -> "Cardboard" to "Please dispose in the Yellow Bin with paper"
            "wood" -> "Wood" to "Please dispose in the Green Bin"
            "textile" -> "Textile" to "Check local textile recycling programs"
            "rubber" -> "Rubber" to "Check local rubber recycling programs"
            else -> "Unknown" to "Unable to classify. Please try again with a clearer image."
        }
    }
}
