package com.example.ro.vao

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.R
import com.example.ro.SessionManager
import com.example.ro.VaoAssignedComplaintDetailActivity
import com.example.ro.VaoNewComplaintDetailActivity
import com.example.ro.VaoResolvedComplaintDetailActivity
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import kotlinx.coroutines.launch

class VaoComplaintsListFragment : Fragment(R.layout.fragment_vao_complaints_list) {

    enum class TabType {
        NEW,
        ASSIGNED,
        RESOLVED,
    }

    private var tabType: TabType = TabType.NEW
    private var adapter: VaoComplaintAdapter? = null
    private var rv: RecyclerView? = null
    private var empty: LinearLayout? = null

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            val msg = when (tabType) {
                TabType.NEW -> "No new complaints found"
                TabType.ASSIGNED -> "No complaints in progress"
                TabType.RESOLVED -> "No resolved complaints yet"
            }
            view?.findViewById<android.widget.TextView>(R.id.tvEmptyMessage)?.text = msg
        }
        empty?.visibility = if (isEmpty) View.VISIBLE else View.GONE
        rv?.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tabType = runCatching {
            TabType.valueOf(requireArguments().getString(ARG_TAB_TYPE) ?: TabType.NEW.name)
        }.getOrDefault(TabType.NEW)

        rv = view.findViewById(R.id.rvComplaints)
        empty = view.findViewById(R.id.layoutEmptyState)

        rv!!.layoutManager = LinearLayoutManager(requireContext())
        adapter = VaoComplaintAdapter(
            onPrimaryAction = { complaint ->
                val target = when (tabType) {
                    TabType.NEW -> VaoNewComplaintDetailActivity::class.java
                    TabType.ASSIGNED -> VaoAssignedComplaintDetailActivity::class.java
                    TabType.RESOLVED -> VaoResolvedComplaintDetailActivity::class.java
                }
                startActivity(
                    Intent(requireContext(), target)
                        .putExtra(EXTRA_COMPLAINT_ID, complaint.id)
                )
            }
        )
        rv!!.adapter = adapter

        fetchComplaints(tabType, adapter!!, rv!!, empty!!)
    }

    override fun onResume() {
        super.onResume()
        val a = adapter
        val r = rv
        val e = empty
        if (a != null && r != null && e != null) {
            fetchComplaints(tabType, a, r, e)
        }
    }

    private fun fetchComplaints(
        tabType: TabType,
        adapter: VaoComplaintAdapter,
        rv: RecyclerView,
        empty: LinearLayout,
    ) {
        val token = SessionManager(requireContext()).getAccessToken()
        if (token.isNullOrBlank()) {
            Toast.makeText(requireContext(), "Please login as VAO", Toast.LENGTH_LONG).show()
            return
        }

        view?.findViewById<View>(R.id.loadingProgress)?.visibility = View.VISIBLE
        empty.visibility = View.GONE
        rv.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val res = if (tabType == TabType.NEW) {
                    ApiClient.api.getVaoVillageComplaintsByStatus("Bearer $token", "AWAITING_ASSIGNMENT")
                } else {
                    ApiClient.api.getVaoVillageComplaints("Bearer $token")
                }

                if (res.isSuccessful && res.body() != null) {
                    var list = res.body()!!
                    if (tabType == TabType.RESOLVED) {
                        list = list.filter { it.status == "RESOLVED" || it.status == "VERIFIED" || it.status == "CLOSED" }
                    } else if (tabType == TabType.ASSIGNED) {
                        list = list.filter { it.status == "ASSIGNED" || it.status == "PENDING" || it.status == "IN_PROGRESS" }
                    }
                    
                    val uiList = list.map { VaoApiMapper.toUiModel(it) }
                    adapter.submit(uiList)

                    val showEmpty = uiList.isEmpty()
                    view?.findViewById<View>(R.id.loadingProgress)?.visibility = View.GONE
                    updateEmptyState(showEmpty)
                } else {
                    view?.findViewById<View>(R.id.loadingProgress)?.visibility = View.GONE
                    Toast.makeText(requireContext(), ApiErrorParser.message(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                view?.findViewById<View>(R.id.loadingProgress)?.visibility = View.GONE
                Toast.makeText(requireContext(), e.message ?: "Network error", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun demoComplaints(tabType: TabType): List<VaoComplaintUiModel> {
        return when (tabType) {
            TabType.NEW -> listOf(
                VaoComplaintUiModel(
                    id = "#CPT12345",
                    priority = "High",
                    title = "Overflowing Bin",
                    location = "Main Street - 7",
                    reportedBy = "Anser",
                    timeAgo = "1 hour ago",
                )
            )

            TabType.ASSIGNED -> listOf(
                VaoComplaintUiModel(
                    id = "#CPT071106",
                    priority = "Medium",
                    title = "Broken Light",
                    location = "Main Street - 7",
                    reportedBy = "Anser",
                    timeAgo = "2 hours ago",
                    assignedWorker = "Mark Wilson",
                    statusQueue = "2nd in Queue",
                )
            )

            TabType.RESOLVED -> listOf(
                VaoComplaintUiModel(
                    id = "#CPT99887",
                    priority = "Low",
                    title = "Missed Collection",
                    location = "Avenue 4",
                    reportedBy = "Anser",
                    timeAgo = "Today",
                    assignedWorker = "Mark Wilson",
                    statusQueue = "Resolved",
                )
            )
        }
    }

    companion object {
        private const val ARG_TAB_TYPE = "tabType"
        const val EXTRA_COMPLAINT_ID = "complaintId"

        fun newInstance(type: TabType): VaoComplaintsListFragment {
            val f = VaoComplaintsListFragment()
            f.arguments = Bundle().apply {
                putString(ARG_TAB_TYPE, type.name)
            }
            return f
        }
    }
}
