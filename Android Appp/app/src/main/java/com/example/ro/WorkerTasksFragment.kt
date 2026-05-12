package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.ComplaintResponse
import com.example.ro.worker.WorkerTaskAdapter
import com.example.ro.worker.WorkerTaskUiModel
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch


class WorkerTasksFragment : Fragment() {

	private var allItems: List<WorkerTaskUiModel> = emptyList()
	private var selectedStatus: String? = null
	private var initialStatusApplied: Boolean = false

	override fun onCreateView(
		inflater: LayoutInflater,
		container: ViewGroup?,
		savedInstanceState: Bundle?,
	): View {
		return inflater.inflate(R.layout.fragment_worker_tasks, container, false)
	}

	override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
		super.onViewCreated(view, savedInstanceState)

		val recycler = view.findViewById<RecyclerView>(R.id.rvWorkerTasks)
		recycler.layoutManager = LinearLayoutManager(requireContext())

		val adapter = WorkerTaskAdapter { task ->
			startActivity(
				Intent(requireContext(), WorkerTasksDetails::class.java)
					.putExtra(WorkerHomeFragment.EXTRA_COMPLAINT_ID, task.complaintId)
			)
		}
		recycler.adapter = adapter

		val tabs = view.findViewById<TabLayout>(R.id.tabTaskStatus)
		selectedStatus = arguments?.getString(ARG_STATUS)
		tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
			override fun onTabSelected(tab: TabLayout.Tab) {
				selectedStatus = when (tab.position) {
					1 -> "ASSIGNED"
					2 -> "IN_PROGRESS"
					3 -> "RESOLVED"
					else -> null
				}
				loadTasks(adapter)
			}

			override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
			override fun onTabReselected(tab: TabLayout.Tab?) = Unit
		})


		if (!initialStatusApplied) {
			initialStatusApplied = true
			val tabIndex = when (selectedStatus) {
				"ASSIGNED" -> 1
				"IN_PROGRESS" -> 2
				"RESOLVED" -> 3
				else -> 0
			}
			if (tabIndex != 0) {
				tabs.getTabAt(tabIndex)?.select()
			} else {
				loadTasks(adapter)
			}
		}
	}

	private fun loadTasks(adapter: WorkerTaskAdapter) {
		val token = SessionManager(requireContext()).getAccessToken()
		if (token.isNullOrBlank()) return

		view?.findViewById<View>(R.id.loadingProgress)?.visibility = View.VISIBLE
		(activity as? WorkerDashboardActivity)?.setGlobalLoading(true)
		view?.findViewById<View>(R.id.rvWorkerTasks)?.visibility = View.GONE
		view?.findViewById<View>(R.id.layoutEmptyState)?.visibility = View.GONE

		viewLifecycleOwner.lifecycleScope.launch {
			try {
				val response = ApiClient.api.getWorkerComplaints("Bearer $token")

				if (response.isSuccessful && response.body() != null) {
					var list = response.body()!!
					if (selectedStatus != null) {
						list = if (selectedStatus == "RESOLVED") {
							list.filter { it.status == "RESOLVED" || it.status == "VERIFIED" || it.status == "CLOSED" }
						} else {
							list.filter { it.status == selectedStatus }
						}
					}
					allItems = list.map { toTaskUi(it) }
					adapter.submit(allItems)

					updateEmptyState(allItems.isEmpty())
				} else {
					toast(ApiErrorParser.message(response))
				}
			} catch (e: Exception) {
				toast(e.message ?: "Network error")
			} finally {
				view?.findViewById<View>(R.id.loadingProgress)?.visibility = View.GONE
				(activity as? WorkerDashboardActivity)?.setGlobalLoading(false)
			}
		}
	}

	private fun updateEmptyState(isEmpty: Boolean) {
		val emptyLayout = view?.findViewById<View>(R.id.layoutEmptyState) ?: return
		val rv = view?.findViewById<View>(R.id.rvWorkerTasks) ?: return

		if (isEmpty) {
			val msg = when (selectedStatus) {
				"ASSIGNED" -> "No tasks assigned yet"
				"IN_PROGRESS" -> "No tasks currently in progress"
				"RESOLVED" -> "No resolved tasks yet"
				else -> "No tasks found"
			}
			view?.findViewById<TextView>(R.id.tvEmptyMessage)?.text = msg
			emptyLayout.visibility = View.VISIBLE
			rv.visibility = View.GONE
		} else {
			emptyLayout.visibility = View.GONE
			rv.visibility = View.VISIBLE
		}
	}


	private fun toTaskUi(c: ComplaintResponse): WorkerTaskUiModel {
		val priority = when (c.priority ?: 2) {
			3 -> "High Priority"
			1 -> "Low Priority"
			else -> "Medium Priority"
		}

		val imageUrl = when {
			!c.beforeImageUrls.isNullOrEmpty() -> c.beforeImageUrls.firstOrNull()
			!c.beforeImageUrl.isNullOrBlank() -> c.beforeImageUrl
			else -> null
		}

		return WorkerTaskUiModel(
			complaintId = c.complaintId,
			title = c.category ?: "Complaint",
			location = c.areaName ?: "-",
			status = c.status ?: "ASSIGNED",
			createdAt = c.createdAt ?: "",
			priority = priority,
			imageUrl = imageUrl,
		)
	}

	private fun toast(message: String) {
		android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_LONG).show()
	}

	companion object {
		private const val ARG_STATUS = "status"

		fun newInstance(status: String?): WorkerTasksFragment {
			return WorkerTasksFragment().apply {
				arguments = Bundle().apply {
					if (!status.isNullOrBlank()) putString(ARG_STATUS, status)
				}
			}
		}
	}

}
