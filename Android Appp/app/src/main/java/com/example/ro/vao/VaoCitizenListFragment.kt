package com.example.ro.vao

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
import com.example.ro.VaoCitizenApprovalAdapter
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.VaoCitizenDecision
import com.example.ro.api.VaoCitizenDecisionRequest
import com.example.ro.api.VaoCitizenSummaryResponse
import kotlinx.coroutines.launch

class VaoCitizenListFragment : Fragment(R.layout.fragment_vao_citizens_list) {

    enum class TabType {
        PENDING,
        APPROVED,
        REJECTED,
    }

    private var tabType: TabType = TabType.PENDING
    private var adapter: VaoCitizenApprovalAdapter? = null
    private var rv: RecyclerView? = null
    private var empty: LinearLayout? = null
    private var progress: View? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tabType = runCatching {
            TabType.valueOf(requireArguments().getString(ARG_TAB_TYPE) ?: TabType.PENDING.name)
        }.getOrDefault(TabType.PENDING)

        rv = view.findViewById(R.id.rvCitizens)
        empty = view.findViewById(R.id.layoutEmptyState)
        progress = view.findViewById(R.id.loadingProgress)

        rv!!.layoutManager = LinearLayoutManager(requireContext())
        adapter = VaoCitizenApprovalAdapter(
            onApprove = { citizen -> decideCitizen(citizen, VaoCitizenDecision.APPROVE) },
            onReject = { citizen -> decideCitizen(citizen, VaoCitizenDecision.REJECT) },
            onImageClick = { url ->
                (activity as? com.example.ro.VaoDashboardActivity)?.showImagePopup(url)
            }
        )
        rv!!.adapter = adapter

        fetchCitizens()
    }

    override fun onResume() {
        super.onResume()
        fetchCitizens()
    }

    private fun fetchCitizens() {
        val token = SessionManager(requireContext()).getAccessToken()
        if (token.isNullOrBlank()) return

        progress?.visibility = View.VISIBLE
        empty?.visibility = View.GONE
        rv?.visibility = View.GONE

        lifecycleScope.launch {
            try {
                android.util.Log.d("VaoCitizenList", "Fetching $tabType list...")
                val list = when (tabType) {
                    TabType.PENDING -> {
                        val res = ApiClient.api.getVaoPendingCitizens("Bearer $token")
                        android.util.Log.d("VaoCitizenList", "Pending Response: ${res.isSuccessful}, size=${res.body()?.size}")
                        if (res.isSuccessful) res.body() ?: emptyList() else emptyList()
                    }
                    TabType.APPROVED -> {
                        val res = ApiClient.api.getVaoAllCitizens("Bearer $token")
                        android.util.Log.d("VaoCitizenList", "All (for Approved) Response: ${res.isSuccessful}, size=${res.body()?.size}")
                        if (res.isSuccessful) {
                            res.body()?.filter { it.status.equals("ACTIVE", ignoreCase = true) } ?: emptyList()
                        } else emptyList()
                    }
                    TabType.REJECTED -> {
                        val res = ApiClient.api.getVaoAllCitizens("Bearer $token")
                        android.util.Log.d("VaoCitizenList", "All (for Rejected) Response: ${res.isSuccessful}, size=${res.body()?.size}")
                        if (res.isSuccessful) {
                            res.body()?.filter { it.status.equals("REJECTED", ignoreCase = true) } ?: emptyList()
                        } else emptyList()
                    }
                }
                android.util.Log.d("VaoCitizenList", "Submitting ${list.size} items to adapter for $tabType")

                adapter?.submit(list)
                adapter?.setShowDecisionButtons(tabType == TabType.PENDING)

                // Update activity tab text to match actual count
                (activity as? com.example.ro.VaoDashboardActivity)?.updateCitizenTabCount(tabType, list.size)

                val showEmpty = list.size == 0
                if (showEmpty) {
                    val msg = when (tabType) {
                        TabType.PENDING -> "No pending citizens to approve"
                        TabType.APPROVED -> "No active citizens found"
                        TabType.REJECTED -> "No rejected applications"
                    }
                    view?.findViewById<android.widget.TextView>(R.id.tvEmptyMessage)?.text = msg
                }

                progress?.visibility = View.GONE
                empty?.visibility = if (showEmpty) View.VISIBLE else View.GONE
                rv?.visibility = if (showEmpty) View.GONE else View.VISIBLE
            } catch (e: Exception) {
                progress?.visibility = View.GONE
                empty?.visibility = View.VISIBLE
                view?.findViewById<android.widget.TextView>(R.id.tvEmptyMessage)?.text = "Error loading data"
            }
        }
    }

    private fun decideCitizen(citizen: VaoCitizenSummaryResponse, decision: VaoCitizenDecision) {
        val token = SessionManager(requireContext()).getAccessToken()
        if (token.isNullOrBlank()) return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.decideVaoCitizen(
                    authorization = "Bearer $token",
                    request = VaoCitizenDecisionRequest(
                        citizenInternalId = citizen.citizenInternalId,
                        decision = decision,
                    )
                )

                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), if (decision == VaoCitizenDecision.APPROVE) "Approved" else "Rejected", Toast.LENGTH_SHORT).show()
                    fetchCitizens()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.message(res), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), e.message ?: "Network error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val ARG_TAB_TYPE = "tabType"

        fun newInstance(type: TabType): VaoCitizenListFragment {
            val f = VaoCitizenListFragment()
            f.arguments = Bundle().apply {
                putString(ARG_TAB_TYPE, type.name)
            }
            return f
        }
    }
}
