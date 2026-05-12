package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.ComplaintResponse
import kotlinx.coroutines.launch

class ComplaintsFragment : Fragment() {

    private lateinit var emptyLayout: View
    private lateinit var listLayout: View
    private lateinit var recyclerView: RecyclerView
    
    private lateinit var tabAll: TextView
    private lateinit var tabProgress: TextView
    private lateinit var tabResolved: TextView

    private var allComplaints = mutableListOf<Complaint>()

    private enum class ComplaintScope { MY, VILLAGE }

    private var currentScope: ComplaintScope = ComplaintScope.MY
    private var initialFilter: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val view = inflater.inflate(R.layout.fragment_complaints, container, false)

        emptyLayout = view.findViewById(R.id.emptyLayout)
        listLayout = view.findViewById(R.id.listLayout)
        recyclerView = view.findViewById(R.id.recyclerComplaints)

        tabAll = view.findViewById(R.id.tabAll)
        tabProgress = view.findViewById(R.id.tabProgress)
        tabResolved = view.findViewById(R.id.tabResolved)

        tabAll.setOnClickListener {
            updateTabStyle(it as TextView, listOf(tabProgress, tabResolved))
            applyCurrentFilters()
        }

        tabProgress.setOnClickListener {
            updateTabStyle(it as TextView, listOf(tabAll, tabResolved))
            applyCurrentFilters()
        }

        tabResolved.setOnClickListener {
            updateTabStyle(it as TextView, listOf(tabAll, tabProgress))
            applyCurrentFilters()
        }

        val registerClick = View.OnClickListener {
            (activity as? MainActivity)?.replaceFragment(AddComplaintFragment(), tabId = R.id.nav_scan)
        }
        view.findViewById<Button>(R.id.btnRegisterEmpty).setOnClickListener(registerClick)
        view.findViewById<Button>(R.id.btnRegisterBottom).setOnClickListener(registerClick)

        initialFilter = arguments?.getString("INITIAL_FILTER")

        return view
    }

    private fun applyCurrentFilters() {
        val tabFilter = when {
            tabProgress.background != null -> "In Progress"
            tabResolved.background != null -> "Resolved"
            else -> "All"
        }

        val filtered = if (tabFilter == "All") {
            allComplaints
        } else {
            allComplaints.filter { it.status == tabFilter }
        }

        updateUI(filtered)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fetchComplaints(currentScope)
    }

    override fun onResume() {
        super.onResume()
        fetchComplaints(currentScope)
    }

    private fun fetchComplaints(scope: ComplaintScope) {
        val token = SessionManager(requireContext()).getAccessToken()
        if (token.isNullOrBlank()) {
            allComplaints = mutableListOf()
            updateUI(allComplaints)
            return
        }

        view?.findViewById<View>(R.id.complaintsProgress)?.visibility = View.VISIBLE
        (activity as? MainActivity)?.setGlobalLoading(true)
        emptyLayout.visibility = View.GONE
        listLayout.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = when (scope) {
                    ComplaintScope.MY -> ApiClient.api.getMyComplaints("Bearer $token")
                    ComplaintScope.VILLAGE -> ApiClient.api.getVillageComplaints("Bearer $token")
                }
                if (!res.isSuccessful || res.body() == null) {
                    allComplaints = mutableListOf()
                    updateUI(allComplaints)
                    return@launch
                }

                val ui = res.body()!!.map { it.toUiComplaint() }
                allComplaints = ui.toMutableList()
                
                if (initialFilter != null) {
                    applyInitialFilter()
                    initialFilter = null 
                } else {
                    updateUI(allComplaints)
                }
                
            } catch (_: Exception) {
                allComplaints = mutableListOf()
            } finally {
                view?.findViewById<View>(R.id.complaintsProgress)?.visibility = View.GONE
                (activity as? MainActivity)?.setGlobalLoading(false)
                
                if (initialFilter != null) {
                    applyInitialFilter()
                    initialFilter = null 
                } else {
                    applyCurrentFilters()
                }
            }
        }
    }

    private fun applyInitialFilter() {
        when (initialFilter) {
            "IN_PROGRESS" -> {
                updateTabStyle(tabProgress, listOf(tabAll, tabResolved))
                updateUI(allComplaints.filter { it.status == "In Progress" })
            }
            "RESOLVED" -> {
                updateTabStyle(tabResolved, listOf(tabAll, tabProgress))
                updateUI(allComplaints.filter { it.status == "Resolved" })
            }
            "HIGH_PRIORITY" -> {
                updateTabStyle(tabAll, listOf(tabProgress, tabResolved))
                updateUI(allComplaints.filter { it.priority == "High" })
            }
            else -> {
                updateTabStyle(tabAll, listOf(tabProgress, tabResolved))
                updateUI(allComplaints)
            }
        }
    }

    private fun ComplaintResponse.toUiComplaint(): Complaint {
        val statusLabel = mapStatusLabel(status)
        val date = createdAt?.take(10) ?: ""
        val time = createdAt?.let { if (it.length >= 16) it.substring(11, 16) else "" } ?: ""
        val title = prettyEnum(category) ?: "Complaint"
        val location = areaName ?: ""

        val urls = when {
            !beforeImageUrls.isNullOrEmpty() -> beforeImageUrls.filter { !it.isNullOrBlank() }
            !beforeImageUrl.isNullOrBlank() -> listOf(beforeImageUrl)
            else -> emptyList()
        }

        return Complaint(
            id = "#${complaintId}",
            title = title,
            location = location,
            date = date,
            time = time,
            status = statusLabel,
            priority = mapPriority(priority),
            imageUrls = urls
        )
    }

    private fun mapStatusLabel(raw: String?): String {
        return when (raw?.uppercase()) {
            "RESOLVED", "VERIFIED", "CLOSED" -> "Resolved"
            else -> "In Progress"
        }
    }

    private fun mapPriority(priority: Int?): String {
        val p = priority ?: 1
        return when {
            p >= 4 -> "High"
            p == 3 -> "Medium"
            else -> "Low"
        }
    }

    private fun prettyEnum(value: String?): String? {
        if (value.isNullOrBlank()) return null
        return value
            .lowercase()
            .split('_')
            .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
    }

    private fun updateUI(currentList: List<Complaint>) {
        if (currentList.isEmpty()) {
            val tabFilter = when {
                tabProgress.background != null -> "in progress"
                tabResolved.background != null -> "resolved"
                else -> "all"
            }
            val msg = when (tabFilter) {
                "in progress" -> "No complaints in progress"
                "resolved" -> "No resolved complaints yet"
                else -> "No complaints found"
            }
            view?.findViewById<TextView>(R.id.tvEmptyMessage)?.text = msg

            emptyLayout.visibility = View.VISIBLE
            listLayout.visibility = View.GONE
        } else {
            emptyLayout.visibility = View.GONE
            listLayout.visibility = View.VISIBLE
            setupRecyclerView(currentList)
        }
    }

    private fun setupRecyclerView(data: List<Complaint>) {
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = ComplaintAdapter(
            complaints = data,
            onItemClick = { complaint ->
                val intent = Intent(requireContext(), ComplaintDetailActivity::class.java).apply {
                    putExtra("id", complaint.id)
                    putExtra("title", complaint.title)
                    putExtra("location", complaint.location)
                    putExtra("date", complaint.date)
                    putExtra("time", complaint.time)
                    putExtra("priority", complaint.priority)
                    putExtra("status", complaint.status)
                    putStringArrayListExtra("imageUrls", ArrayList(complaint.imageUrls))
                }
                startActivity(intent)
            },
            onImageClick = { complaint ->
                val first = complaint.imageUrls.firstOrNull()
                if (first != null) {
                    (activity as? MainActivity)?.showImagePopup(first)
                }
            }
        )
    }

    private fun updateTabStyle(selected: TextView, others: List<TextView>) {
        selected.setBackgroundResource(R.drawable.bg_tab_selected)
        selected.setTextColor(resources.getColor(android.R.color.white, null))
        others.forEach {
            it.background = null
            it.setTextColor(resources.getColor(android.R.color.darker_gray, null))
        }
    }
}
