package com.example.ro

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.CreateAreaRequest
import com.example.ro.api.RefreshTokenRequest
import com.example.ro.api.VaoCloseRequest
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import retrofit2.Response

class BackendEndpointHubActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var resultView: TextView
    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_backend_endpoint_hub)

        session = SessionManager(this)
        resultView = findViewById(R.id.tvResult)
        container = findViewById(R.id.actionsContainer)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        addSection("Auth")
        addAction("GET auth/validate") { call { ApiClient.api.validateAuth(auth()) } }
        addAction("POST auth/refresh") {
            val refreshToken = session.getRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                show("No refresh token saved in this session.")
            } else {
                call { ApiClient.api.refreshToken(RefreshTokenRequest(refreshToken)) }
            }
        }
        addAction("POST auth/logout") { call { ApiClient.api.logout(auth()) } }

        when (session.getActiveRole()) {
            "VAO" -> addVaoActions()
            "WORKER" -> addWorkerActions()
            "MAO" -> addMaoActions()
            else -> addCitizenActions()
        }

        addSection("Account Lookup")
        addPromptAction("GET workers/{workerId}/status", session.getAccountId() ?: "") { workerId ->
            call { ApiClient.api.getWorkerStatus(workerId) }
        }
    }

    private fun addCitizenActions() {
        addSection("Citizen")
        addAction("GET citizen/dashboard/refresh") { call { ApiClient.api.refreshCitizenDashboard(auth()) } }
        addAction("GET citizen/profile/status") { call { ApiClient.api.getCitizenProfileStatus(auth()) } }
        addAction("GET citizen/complaints/my/status/ASSIGNED") { call { ApiClient.api.getMyComplaintsByStatus(auth(), "ASSIGNED") } }
        addPromptAction("GET citizen/complaints/{complaintId}") { complaintId ->
            call { ApiClient.api.getCitizenComplaintDetails(auth(), complaintId) }
        }
    }

    private fun addWorkerActions() {
        addSection("Worker")
        addAction("GET workers/dashboard/profile-summary") { call { ApiClient.api.getWorkerDashboardProfileSummary(auth()) } }
        addAction("GET workers/dashboard/refresh") { call { ApiClient.api.refreshWorkerDashboard(auth()) } }
        addAction("GET worker/profile/status") { call { ApiClient.api.getWorkerProfileStatus(auth()) } }
        addAction("POST worker/profile / PUT worker/profile") {
            show("Worker profile completion/update is wired in Retrofit. The polished form can be built next with fields from backend WorkerProfileRequest.")
        }
        addAction("PATCH worker/profile/photo") {
            show("Photo patch is wired. Use the existing image picker/upload flow before sending profilePhotoUrl.")
        }
    }

    private fun addVaoActions() {
        addSection("VAO")
        addAction("GET vao/dashboard") { call { ApiClient.api.getVaoDashboard(auth()) } }
        addAction("GET vao/profile/status") { call { ApiClient.api.getVaoProfileStatus(auth()) } }
        addAction("GET vao/citizens/all") { call { ApiClient.api.getVaoAllCitizens(auth()) } }
        addPromptAction("GET vao/citizens/{citizenId}") { citizenId ->
            call { ApiClient.api.getVaoCitizen(auth(), citizenId) }
        }
        addAction("GET vao/complaints/village/unassigned") { call { ApiClient.api.getVaoUnassignedComplaints(auth()) } }
        addPromptAction("GET vao/complaints/worker/{workerId}") { workerId ->
            call { ApiClient.api.getVaoWorkerComplaints(auth(), workerId) }
        }
        addPromptAction("GET vao/complaints/area/{areaId}") { areaId ->
            call { ApiClient.api.getVaoAreaComplaints(auth(), areaId.toLong()) }
        }
        addPromptAction("POST vao/areas", "Area name") { name ->
            call { ApiClient.api.createVaoArea(auth(), CreateAreaRequest(name)) }
        }
        addPromptAction("POST vao/complaints/{complaintId}/close") { complaintId ->
            call { ApiClient.api.closeVaoComplaint(auth(), complaintId, VaoCloseRequest("Closed from Android endpoint hub")) }
        }
        addAction("POST/PUT vao/profile") {
            show("VAO profile complete/update is wired in Retrofit. The polished profile form can use VaoProfileRequest and the VAO file upload endpoints.")
        }
    }

    private fun addMaoActions() {
        addSection("MAO")
        addPromptAction("GET administration/mao/{maoId}/villages", session.getAccountId() ?: "MAO ID") { maoId ->
            call { ApiClient.api.getMaoVillages(auth(), maoId) }
        }
        addPromptAction("GET administration/vao/{vaoId}/status", "VAO ID") { vaoId ->
            call { ApiClient.api.getVaoStatus(auth(), vaoId) }
        }
        addAction("POST administration/vao/provision/{maoId}") {
            show("VAO provision is wired in Retrofit. The MAO portal form can collect maoId, villageId, name, email, and phoneNumber next.")
        }
        addAction("POST administration/mao/provision") {
            show("MAO provision is wired in Retrofit for higher-admin flows.")
        }
    }

    private fun addSection(title: String) {
        val section = TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(getColor(R.color.text_secondary))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(18), 0, dp(6))
        }
        container.addView(section, container.childCount - 1)
    }

    private fun addAction(label: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }
        container.addView(button, container.childCount - 1)
    }

    private fun addPromptAction(label: String, hint: String = "ID", action: (String) -> Unit) {
        addAction(label) {
            val input = EditText(this).apply {
                this.hint = hint
                setSingleLine(true)
            }

            AlertDialog.Builder(this)
                .setTitle(label)
                .setView(input)
                .setPositiveButton("Run") { _, _ ->
                    val value = input.text.toString().trim()
                    if (value.isBlank()) toast("Value required") else action(value)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun auth(): String {
        val token = session.getAccessToken()
        if (token.isNullOrBlank()) {
            throw IllegalStateException("Please login first.")
        }
        return "Bearer $token"
    }

    private fun <T> call(block: suspend () -> Response<T>) {
        lifecycleScope.launch {
            try {
                show("Loading...")
                val response = block()
                if (response.isSuccessful) {
                    val body = response.body()
                    show(body?.toString() ?: "Success ${response.code()}")
                } else {
                    show("HTTP ${response.code()}: ${response.errorBodyText()}")
                }
            } catch (e: Exception) {
                show(e.message ?: "Network error")
            }
        }
    }

    private fun Response<*>.errorBodyText(): String {
        return errorBody()?.string()?.takeIf { it.isNotBlank() } ?: message()
    }

    private fun show(message: String) {
        resultView.text = message
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
