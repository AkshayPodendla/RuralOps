package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.ComplaintResponse
import com.google.android.material.imageview.ShapeableImageView
import kotlinx.coroutines.launch

class WorkerHomeFragment : Fragment() {

    override fun onResume() {
        super.onResume()
        (activity as? WorkerDashboardActivity)?.updateHeaderForTab(R.id.nav_worker_home)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return inflater.inflate(R.layout.fragment_worker_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.viewAllTasks)?.setOnClickListener {
            (activity as? WorkerDashboardActivity)?.navigateToTab(R.id.nav_worker_tasks)
        }

        view.findViewById<View>(R.id.cardQueue)?.setOnClickListener {
            (activity as? WorkerDashboardActivity)?.navigateToTasks("ASSIGNED")
        }

        view.findViewById<View>(R.id.cardCurrent)?.setOnClickListener {
            (activity as? WorkerDashboardActivity)?.navigateToTasks("IN_PROGRESS")
        }

        view.findViewById<View>(R.id.cardResolvedToday)?.setOnClickListener {
            (activity as? WorkerDashboardActivity)?.navigateToTasks("RESOLVED")
        }

        view.findViewById<View>(R.id.cardResolvedAll)?.setOnClickListener {
            (activity as? WorkerDashboardActivity)?.navigateToTasks()
        }

        view.findViewById<View>(R.id.myTasksBtn)?.setOnClickListener {
            (activity as? WorkerDashboardActivity)?.navigateToTab(R.id.nav_worker_tasks)
        }

        view.findViewById<View>(R.id.scanQuickAction)?.setOnClickListener {
            (activity as? WorkerDashboardActivity)?.openScanWaste()
        }

        view.findViewById<View>(R.id.todayTaskCard)?.setOnClickListener {
            val firstComplaintId = it.getTag(R.id.todayTaskCard) as? String
            if (!firstComplaintId.isNullOrBlank()) {
                startActivity(
                    Intent(requireContext(), WorkerTasksDetails::class.java)
                        .putExtra(EXTRA_COMPLAINT_ID, firstComplaintId)
                )
            }
        }

        loadDashboard(view)
        loadFirstAssignedTask(view)
    }

    private fun loadDashboard(view: View) {
        val token = SessionManager(requireContext()).getAccessToken()
        if (token.isNullOrBlank()) return

        (activity as? WorkerDashboardActivity)?.setGlobalLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.api.getWorkerDashboard("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val d = res.body()!!

                    view.findViewById<TextView>(R.id.inQueueCount)?.text = (d.pendingTasks ?: 0L).toString()
                    view.findViewById<TextView>(R.id.currentCount)?.text = (d.inProgressTasks ?: 0L).toString()
                    view.findViewById<TextView>(R.id.resolvedTodayCount)?.text = (d.completedTasks ?: 0L).toString()
                    view.findViewById<TextView>(R.id.allTimeCount)?.text = (d.totalTasks ?: 0L).toString()

                    val name = d.workerName?.takeIf { it.isNotBlank() }
                    if (!name.isNullOrBlank()) {
                        SessionManager(requireContext()).saveCitizenName(name)
                        (activity as? WorkerDashboardActivity)?.updateDrawerName(name)
                        (activity as? WorkerDashboardActivity)?.findViewById<TextView>(R.id.tvWorkerWelcome)?.text = "Welcome back, $name"
                    }
                }
            } catch (_: Exception) { } finally {
                (activity as? WorkerDashboardActivity)?.setGlobalLoading(false)
            }
        }
    }

    private fun loadFirstAssignedTask(view: View) {
        val token = SessionManager(requireContext()).getAccessToken()
        if (token.isNullOrBlank()) return

        (activity as? WorkerDashboardActivity)?.setGlobalLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.api.getWorkerComplaints("Bearer $token")
                if (res.isSuccessful && !res.body().isNullOrEmpty()) {
                    val task = res.body()!!
                        .sortedWith(compareBy<ComplaintResponse> {
                            when (it.status) {
                                "IN_PROGRESS" -> 0
                                "ASSIGNED" -> 1
                                "RESOLVED" -> 2
                                else -> 3
                            }
                        }.thenByDescending { it.priority ?: 0 })
                        .first()
                    bindTodayTask(view, task)
                }
            } catch (_: Exception) { } finally {
                (activity as? WorkerDashboardActivity)?.setGlobalLoading(false)
            }
        }
    }

    private fun bindTodayTask(view: View, task: ComplaintResponse) {
        view.findViewById<View>(R.id.todayTaskCard)?.setTag(R.id.todayTaskCard, task.complaintId)
        view.findViewById<TextView>(R.id.todayTaskTitle)?.text = task.category ?: "Complaint"
        view.findViewById<TextView>(R.id.todayTaskLocation)?.text = task.areaName ?: task.villageName ?: "-"
        view.findViewById<TextView>(R.id.todayTaskStatus)?.text = (task.status ?: "ASSIGNED").replace('_', ' ')
        view.findViewById<TextView>(R.id.todayTaskPriority)?.text = when (task.priority ?: 2) {
            3 -> "High"
            1 -> "Low"
            else -> "Medium"
        }

        val imageUrl = when {
            !task.beforeImageUrls.isNullOrEmpty() -> task.beforeImageUrls.firstOrNull()
            !task.beforeImageUrl.isNullOrBlank() -> task.beforeImageUrl
            else -> null
        }

        val imageView = view.findViewById<ShapeableImageView>(R.id.todayTaskImage)
        if (!imageUrl.isNullOrBlank()) {
            imageView?.load(imageUrl) {
                placeholder(R.drawable.ic_camera)
                error(R.drawable.ic_camera)
                crossfade(true)
            }
            imageView?.setOnClickListener {
                (activity as? WorkerDashboardActivity)?.showImagePopup(imageUrl)
            }
        } else {
            imageView?.setImageResource(R.drawable.ic_camera)
            imageView?.setOnClickListener(null)
        }
    }

    companion object {
        const val EXTRA_COMPLAINT_ID: String = "complaintId"
    }
}
