package com.example.ro

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.WorkerProfileResponse
import kotlinx.coroutines.launch

class WorkerProfileFragment : Fragment() {

    private var currentPhotoUrl: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return inflater.inflate(R.layout.fragment_worker_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.viewIdCardBtn)?.setOnClickListener {
            startActivity(Intent(requireContext(), WorkerIdCardActivity::class.java))
        }



        view.findViewById<View>(R.id.logoutBtn)?.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout") { _, _ ->
                    SessionManager(requireContext()).clear()
                    val intent = Intent(requireContext(), UnifiedLoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    activity?.finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }


        // Tap avatar to show full-screen image
        view.findViewById<View>(R.id.avatarContainer)?.setOnClickListener {
            showFullScreenImage(currentPhotoUrl)
        }

        loadProfile(view)
    }

    private fun showFullScreenImage(url: String?) {
        (activity as? WorkerDashboardActivity)?.showImagePopup(url)
    }

    private fun loadProfile(view: View) {
        val token = SessionManager(requireContext()).getAccessToken()
        if (token.isNullOrBlank()) return

        (activity as? WorkerDashboardActivity)?.setGlobalLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.api.getWorkerProfile("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    bindProfile(view, res.body()!!)
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            } finally {
                (activity as? WorkerDashboardActivity)?.setGlobalLoading(false)
            }
        }
    }

    private fun bindProfile(view: View, profile: WorkerProfileResponse) {
        val fullName = listOfNotNull(profile.firstName, profile.lastName)
            .joinToString(" ")
            .trim()
            .ifBlank { "Worker" }

        view.findViewById<TextView>(R.id.tvWorkerName)?.text = fullName
        view.findViewById<TextView>(R.id.tvWorkerRole)?.text = profile.workerType?.let { formatEnum(it) } ?: "Field Worker"
        view.findViewById<TextView>(R.id.tvWorkerPhone)?.text = profile.phoneNumber ?: ""
        
        view.findViewById<TextView>(R.id.tvWorkerId)?.text = profile.workerId ?: "-"
        view.findViewById<TextView>(R.id.tvWorkerDepartment)?.text = profile.villageName ?: "Rural Operations"
        view.findViewById<TextView>(R.id.tvWorkerArea)?.text = profile.areaName ?: "-"
        view.findViewById<TextView>(R.id.tvWorkerEmail)?.text = profile.email ?: "-"

        bindRow(view, R.id.rowWorkerId, "Employee ID", profile.workerId ?: "-")
        bindRow(view, R.id.rowDepartment, "Village", profile.villageName ?: "Rural Operations")
        bindRow(view, R.id.rowArea, "Work Zone", profile.areaName ?: "-")
        bindRow(view, R.id.rowEmail, "Email", profile.email ?: "-")

        // Store URL for full-screen tap
        currentPhotoUrl = profile.profilePhotoUrl

        val avatar = view.findViewById<ImageView>(R.id.avatar)
        if (!profile.profilePhotoUrl.isNullOrBlank()) {
            avatar?.load(profile.profilePhotoUrl) {
                placeholder(R.drawable.ic_user)
                error(R.drawable.ic_user)
                crossfade(true)
            }
        } else {
            avatar?.setImageResource(R.drawable.ic_user)
        }

        SessionManager(requireContext()).saveCitizenName(fullName)
        (activity as? WorkerDashboardActivity)?.updateDrawerName(fullName)
        (activity as? WorkerDashboardActivity)?.updateDrawerPhoto(profile.profilePhotoUrl)
    }

    private fun formatEnum(raw: String) = raw
        .lowercase()
        .split('_')
        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }

    private fun bindRow(view: View, rowId: Int, label: String, value: String) {
        val row = view.findViewById<View>(rowId) ?: return
        row.findViewById<TextView>(R.id.label)?.text = label
        row.findViewById<TextView>(R.id.value)?.text = value
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_LONG).show()
    }
}
