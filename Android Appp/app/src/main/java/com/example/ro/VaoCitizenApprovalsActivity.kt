package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.VaoCitizenDecision
import com.example.ro.api.VaoCitizenDecisionRequest
import com.example.ro.api.VaoCitizenSummaryResponse
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch
import coil.load

class VaoCitizenApprovalsActivity : AppCompatActivity() {

    fun showImagePopup(imageUrl: String?) {
        if (imageUrl.isNullOrBlank()) return
        val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setContentView(R.layout.dialog_full_image)
        val iv = dialog.findViewById<ImageView>(R.id.fullImage)
        iv.load(imageUrl)
        iv.setOnClickListener { dialog.dismiss() }
        dialog.findViewById<View>(R.id.fullImage).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private enum class Tab {
        PENDING,
        APPROVED,
        REJECTED
    }

    private lateinit var tabPending: TextView
    private lateinit var tabApproved: TextView
    private lateinit var tabRejected: TextView

    private lateinit var adapter: VaoCitizenApprovalAdapter

    private var activeTab: Tab = Tab.PENDING

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_vao_citizen_approvals)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        tabPending = findViewById(R.id.tabPending)
        tabApproved = findViewById(R.id.tabApproved)
        tabRejected = findViewById(R.id.tabRejected)

        val rvCitizens = findViewById<RecyclerView>(R.id.rvCitizens)
        rvCitizens.layoutManager = LinearLayoutManager(this)

        adapter = VaoCitizenApprovalAdapter(
            onApprove = { citizen ->
                decide(citizen, VaoCitizenDecision.APPROVE)
            },
            onReject = { citizen ->
                decide(citizen, VaoCitizenDecision.REJECT)
            },
            onImageClick = { url ->
                showImagePopup(url)
            }
        )
        rvCitizens.adapter = adapter

        tabPending.setOnClickListener { selectTab(Tab.PENDING) }
        tabApproved.setOnClickListener { selectTab(Tab.APPROVED) }
        tabRejected.setOnClickListener { selectTab(Tab.REJECTED) }

        setupVaoBottomNav(R.id.nav_vao_citizens)

        selectTab(Tab.PENDING)
        refreshStats()
    }

    private fun selectTab(tab: Tab) {
        activeTab = tab

        tabPending.setBackgroundResource(
            if (tab == Tab.PENDING) R.drawable.bg_tab_selected else R.drawable.bg_tab_unselected
        )
        tabApproved.setBackgroundResource(
            if (tab == Tab.APPROVED) R.drawable.bg_tab_selected else R.drawable.bg_tab_unselected
        )
        tabRejected.setBackgroundResource(
            if (tab == Tab.REJECTED) R.drawable.bg_tab_selected else R.drawable.bg_tab_unselected
        )

        val selectedColor = resources.getColor(R.color.white, null)
        val unselectedColor = resources.getColor(R.color.text_secondary, null)

        tabPending.setTextColor(if (tab == Tab.PENDING) selectedColor else unselectedColor)
        tabApproved.setTextColor(if (tab == Tab.APPROVED) selectedColor else unselectedColor)
        tabRejected.setTextColor(if (tab == Tab.REJECTED) selectedColor else unselectedColor)

        adapter.setShowDecisionButtons(tab == Tab.PENDING)
        refreshList(tab)
    }

    private fun refreshStats() {
        val token = SessionManager(this).getAccessToken() ?: return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getVaoCitizenStats("Bearer $token")
                if (!res.isSuccessful || res.body() == null) return@launch

                val stats = res.body()!!
                val pending = stats["pendingApprovals"] ?: 0L
                val approved = stats["approvedCitizens"] ?: stats["activeCitizens"] ?: 0L
                val rejected = stats["rejectedCitizens"] ?: 0L

                tabPending.text = "Pending ($pending)"
                tabApproved.text = "Approved ($approved)"
                tabRejected.text = "Rejected ($rejected)"
            } catch (_: Exception) {
                // ignore (UI still works with list)
            }
        }
    }

    private fun refreshList(tab: Tab) {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            toast("Please login as VAO")
            return
        }

        lifecycleScope.launch {
            try {
                if (tab == Tab.PENDING) {
                    val response = ApiClient.api.getVaoPendingCitizens("Bearer $token")
                    if (response.isSuccessful && response.body() != null) {
                        val list = response.body()!!
                        adapter.submit(list)
                        tabPending.text = "Pending (${list.size})"
                    } else {
                        toast(ApiErrorParser.message(response))
                    }
                } else {
                    val response = ApiClient.api.getVaoAllCitizens("Bearer $token")
                    if (response.isSuccessful && response.body() != null) {
                        val all = response.body()!!
                        val wanted = if (tab == Tab.APPROVED) "ACTIVE" else "REJECTED"
                        val filtered = all.filter { it.status.equals(wanted, ignoreCase = true) }
                        adapter.submit(filtered)
                        if (tab == Tab.APPROVED) {
                            tabApproved.text = "Approved (${filtered.size})"
                        } else {
                            tabRejected.text = "Rejected (${filtered.size})"
                        }
                    } else {
                        toast(ApiErrorParser.message(response))
                    }
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun decide(citizen: VaoCitizenSummaryResponse, decision: VaoCitizenDecision) {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            toast("Please login as VAO")
            return
        }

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
                    toast(if (decision == VaoCitizenDecision.APPROVE) "Approved" else "Rejected")
                    refreshStats()
                    refreshList(activeTab)
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
}
