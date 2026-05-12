package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.ComplaintResponse
import coil.load
import kotlinx.coroutines.launch

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    override fun onResume() {
        super.onResume()
        view?.let {
            loadProfile(it)
            loadActivityStats(it)
        }
        (activity as? MainActivity)?.updateHeaderForTab(R.id.nav_profile)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.btnEdit)?.setOnClickListener {
            (activity as? MainActivity)?.replaceFragment(EditProfileFragment(), tabId = R.id.nav_profile)
        }

        // --- Menu List Navigation ---

        // Citizen ID Card
        view.findViewById<View>(R.id.menuCitizenCard).apply {
            findViewById<TextView>(R.id.tvMenuTitle).text = "Citizen ID Card"
            findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(R.drawable.ic_id_card)
            setOnClickListener {
                startActivity(Intent(requireContext(), CitizenIdCardActivity::class.java))
            }
        }

        // Settings
        view.findViewById<View>(R.id.menuSettings).apply {
            findViewById<TextView>(R.id.tvMenuTitle).text = "Settings"
            findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(R.drawable.ic_settings)
            setOnClickListener {
                startActivity(Intent(requireContext(), SettingsActivity::class.java))
            }
        }

        // Logout
        view.findViewById<View>(R.id.menuLogout).apply {
            findViewById<TextView>(R.id.tvMenuTitle).text = "Logout"
            findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(R.drawable.ic_log_out)
            findViewById<TextView>(R.id.tvMenuTitle).setTextColor(android.graphics.Color.RED)
            findViewById<ImageView>(R.id.ivMenuIcon).imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.RED)
            setOnClickListener {
                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setPositiveButton("Logout") { _, _ ->
                        SessionManager(requireContext()).clear()
                        val intent = Intent(requireContext(), UnifiedLoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        activity?.finish()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }
    }

    private fun loadProfile(view: View) {
        val session = SessionManager(requireContext())
        val token = session.getAccessToken()
        if (token.isNullOrBlank()) return

        (activity as? MainActivity)?.setGlobalLoading(true)

        val tvName = view.findViewById<TextView>(R.id.tvProfileName)
        val tvEmail = view.findViewById<TextView>(R.id.tvProfileEmail)
        val ivAvatar = view.findViewById<ImageView>(R.id.ivProfileAvatar)

        tvName.text = session.getCitizenName() ?: "User"

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.api.getCitizenProfile("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val p = res.body()!!
                    val name = listOfNotNull(p.firstName, p.lastName).joinToString(" ").trim()
                    if (name.isNotBlank()) {
                        tvName.text = name
                        session.saveCitizenName(name)
                        (activity as? MainActivity)?.refreshDrawerHeader()
                    }
                    tvEmail.text = p.email ?: session.getEmail().orEmpty()
                    val url = p.profilePhotoUrl
                    if (!url.isNullOrBlank()) {
                        ivAvatar.load(url) {
                            crossfade(true)
                            placeholder(R.drawable.ic_user)
                            error(R.drawable.ic_user)
                        }
                        ivAvatar.setOnClickListener {
                            (activity as? MainActivity)?.showImagePopup(url)
                        }
                    }
                }
            } catch (_: Exception) { } finally {
                (activity as? MainActivity)?.setGlobalLoading(false)
            }
        }
    }

    private fun loadActivityStats(view: View) {
        val session = SessionManager(requireContext())
        val token = session.getAccessToken()
        if (token.isNullOrBlank()) return

        (activity as? MainActivity)?.setGlobalLoading(true)

        val statRaised = view.findViewById<View>(R.id.statComplaintsRaised)
        val statResolved = view.findViewById<View>(R.id.statResolved)

        statRaised.findViewById<TextView>(R.id.tvStatLabel).text = "Complaints"
        statResolved.findViewById<TextView>(R.id.tvStatLabel).text = "Resolved"

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.api.getMyComplaints("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val list = res.body()!!
                    val total = list.size
                    val resolved = list.count { isResolved(it.status) }

                    statRaised.findViewById<TextView>(R.id.tvStatValue).text = total.toString()
                    statResolved.findViewById<TextView>(R.id.tvStatValue).text = resolved.toString()
                }
            } catch (_: Exception) { } finally {
                (activity as? MainActivity)?.setGlobalLoading(false)
            }
        }
    }

    private fun isResolved(raw: String?): Boolean {
        return when (raw?.trim()?.uppercase()) {
            "RESOLVED", "VERIFIED", "CLOSED" -> true
            else -> false
        }
    }
}