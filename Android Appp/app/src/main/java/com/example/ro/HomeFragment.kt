package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import kotlinx.coroutines.launch

class HomeFragment : Fragment(R.layout.fragment_home) {

    override fun onResume() {
        super.onResume()
        view?.let {
            refreshComplaintStats(it)
        }
        (activity as? MainActivity)?.refreshDrawerHeader()
        (activity as? MainActivity)?.updateHeaderForTab(R.id.nav_home)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Navigation through MainActivity
        val activity = activity as? MainActivity

        // Setup Quick Actions
        view.findViewById<View>(R.id.btnRegister)?.setOnClickListener {
            (activity as? MainActivity)?.replaceFragment(AddComplaintFragment(), tabId = R.id.nav_scan)
        }

        view.findViewById<View>(R.id.btnClassify)?.setOnClickListener {
            (activity as? MainActivity)?.replaceFragment(ClassifyFragment(), tabId = R.id.nav_scan)
        }

        view.findViewById<View>(R.id.btnAwareness)?.setOnClickListener {
            (activity as? MainActivity)?.replaceFragment(AwarenessFragment(), tabId = R.id.nav_awareness)
        }

        // Stat Card Click Listeners
        view.findViewById<View>(R.id.cardTotalComplaints)?.setOnClickListener { openComplaintsWithFilter("ALL") }
        view.findViewById<View>(R.id.cardInProgress)?.setOnClickListener { openComplaintsWithFilter("IN_PROGRESS") }
        view.findViewById<View>(R.id.cardResolved)?.setOnClickListener { openComplaintsWithFilter("RESOLVED") }
        view.findViewById<View>(R.id.cardHighPriority)?.setOnClickListener { openComplaintsWithFilter("HIGH_PRIORITY") }

        refreshComplaintStats(view)
    }

    private fun openComplaintsWithFilter(filter: String) {
        val fragment = ComplaintsFragment().apply {
            arguments = Bundle().apply {
                putString("INITIAL_FILTER", filter)
            }
        }
        (activity as? MainActivity)?.replaceFragment(fragment, tabId = R.id.nav_complaints)
    }

    private fun refreshComplaintStats(root: View) {
        val session = SessionManager(requireContext())
        val token = session.getAccessToken()
        if (token.isNullOrBlank()) {
            root.findViewById<TextView>(R.id.tvTotalComplaints)?.text = "0"
            root.findViewById<TextView>(R.id.tvInProgress)?.text = "0"
            root.findViewById<TextView>(R.id.tvResolved)?.text = "0"
            root.findViewById<TextView>(R.id.tvHighPriority)?.text = "0"
            return
        }

        (activity as? MainActivity)?.setGlobalLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.api.getMyComplaints("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val list = res.body()!!
                    val total = list.size
                    val resolved = list.count { isResolved(it.status) }
                    val inProgress = total - resolved
                    val highPriority = list.count { isHighPriority(it.priority) }

                    root.findViewById<TextView>(R.id.tvTotalComplaints)?.text = total.toString()
                    root.findViewById<TextView>(R.id.tvInProgress)?.text = inProgress.toString()
                    root.findViewById<TextView>(R.id.tvResolved)?.text = resolved.toString()
                    root.findViewById<TextView>(R.id.tvHighPriority)?.text = highPriority.toString()
                    
                    root.findViewById<TextView>(R.id.tvImpactText)?.text = 
                        "You have helped resolve $resolved community issues. Thank you for your contribution!"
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

    private fun isHighPriority(priority: Int?): Boolean {
        return (priority ?: 1) >= 4
    }
}
