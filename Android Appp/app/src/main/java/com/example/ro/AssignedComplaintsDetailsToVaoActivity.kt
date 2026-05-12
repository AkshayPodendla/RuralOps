package com.example.ro

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AssignedComplaintDetailsActivity : AppCompatActivity() {

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_assigned_complaint_details_to_vao)

        // 1. Initialize Top Card Views
        val txtTitle = findViewById<TextView>(R.id.txtTitleDetail)
        val txtLocation = findViewById<TextView>(R.id.txtLocationDetail)
        val txtReportedBy = findViewById<TextView>(R.id.txtReportedBy)
        val txtWorkerName = findViewById<TextView>(R.id.txtWorkerNameTop)

        // 2. Initialize Description View
        val txtDescription = findViewById<TextView>(R.id.txtDescriptionDetail)

        // 3. Initialize Buttons
        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val btnReassign = findViewById<Button>(R.id.btnReassign)
        val btnResolved = findViewById<Button>(R.id.btnResolved)

        // 4. Get Data from Intent (Passed from Adapter)
        val title = intent.getStringExtra("TITLE") ?: "Broken Light"
        val location = intent.getStringExtra("LOCATION") ?: "Main Street - 7"
        val citizen = intent.getStringExtra("CITIZEN") ?: "Anser"
        val worker = "Mark Wilson" // Mocking currently assigned worker

        // 5. Set Data to Views
        txtTitle.text = title
        txtLocation.text = location
        txtReportedBy.text = "Citizen: $citizen"
        txtWorkerName.text = "Worker: $worker"

        // Use intent to pass description if dynamic, otherwise default placeholder
        val description = intent.getStringExtra("DESC") ?: "The street light is flickering and eventually goes out, making the road unsafe."
        txtDescription.text = description

        // 6. Click Listeners
        btnBack.setOnClickListener { finish() }

        btnReassign.setOnClickListener {
            Toast.makeText(this, "Opening Worker Reassignment...", Toast.LENGTH_SHORT).show()
        }

        btnResolved.setOnClickListener {
            // Logic to update database status to Resolved
            Toast.makeText(this, "Marking as Resolved...", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}