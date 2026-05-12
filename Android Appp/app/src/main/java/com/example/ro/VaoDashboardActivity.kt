package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import android.widget.ImageView
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import coil.load
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.api.VaoCitizenDecision
import com.example.ro.api.VaoCitizenDecisionRequest
import com.example.ro.api.VaoCitizenSummaryResponse
import com.example.ro.api.VaoDashboardResponse
import com.example.ro.api.VaoProfileResponse
import com.example.ro.api.WorkerProvisionRequest
import com.example.ro.api.WorkerSummaryResponse
import com.example.ro.vao.VaoComplaintsListFragment
import com.example.ro.vao.VaoCitizenListFragment
import com.example.ro.vao.VaoWorkerAdapter
import com.example.ro.vao.VaoWorkerUiModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class VaoDashboardActivity : AppCompatActivity() {

    private enum class CitizenTab {
        PENDING,
        APPROVED,
        REJECTED
    }

    private var currentTabId: Int = R.id.nav_vao_home
    private var currentVaoPhotoUrl: String? = null
    private val tabHistory: ArrayDeque<Int> = ArrayDeque()
    private var programmaticBottomNavSelection: Boolean = false

    // Citizens content wiring
    private var citizensMediator: TabLayoutMediator? = null

    // Complaints content wiring
    private var complaintsMediator: TabLayoutMediator? = null

    // Workers content wiring
    private var workersAll: List<VaoWorkerUiModel> = emptyList()
    private var workersLoading: Boolean = false

    // Profile content wiring
    private var profileLoading: Boolean = false

    // Home dashboard wiring
    private var homeLoading: Boolean = false

    private fun setGlobalLoading(isVisible: Boolean) {
        findViewById<View>(R.id.vaoGlobalProgress)?.visibility = if (isVisible) View.VISIBLE else View.GONE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_vao_portal)

        val drawerLayout = findViewById<DrawerLayout>(R.id.vaoDrawerLayout)

        findViewById<ImageView>(R.id.btnVaoMenu)?.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        findViewById<ImageView>(R.id.btnVaoBack)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_home)
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.vaoBottomNav)
        bottomNav.selectedItemId = currentTabId
        bottomNav.setOnItemSelectedListener { item ->
            if (programmaticBottomNavSelection) return@setOnItemSelectedListener true
            if (item.itemId == currentTabId) return@setOnItemSelectedListener true

            tabHistory.addLast(currentTabId)
            showPortalTab(item.itemId)
            true
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                        drawerLayout.closeDrawer(GravityCompat.START)
                        return
                    }

                    val previous = if (tabHistory.isEmpty()) null else tabHistory.removeLast()
                    if (previous != null) {
                        programmaticBottomNavSelection = true
                        bottomNav.selectedItemId = previous
                        programmaticBottomNavSelection = false
                        showPortalTab(previous, pushToHistory = false)
                    } else {
                        finish()
                    }
                }
            }
        )

        findViewById<MaterialCardView>(R.id.actionPendingApprovals)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_citizens)
            selectCitizenTabSafe(CitizenTab.PENDING)
        }

        findViewById<MaterialCardView>(R.id.actionViewComplaints)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_complaints)
            selectComplaintsPage(0)
        }

        findViewById<MaterialCardView>(R.id.actionManageWorkers)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_workers)
        }

        findViewById<MaterialCardView>(R.id.actionReports)?.setOnClickListener {
            Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialCardView>(R.id.cardTotalCitizens)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_citizens)
            selectCitizenTabSafe(CitizenTab.APPROVED)
        }

        findViewById<MaterialCardView>(R.id.cardPendingApprovals)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_citizens)
            selectCitizenTabSafe(CitizenTab.PENDING)
        }

        findViewById<MaterialCardView>(R.id.cardTotalComplaints)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_complaints)
            selectComplaintsPage(0)
        }

        findViewById<MaterialCardView>(R.id.cardInProgress)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_complaints)
            selectComplaintsPage(1)
        }

        findViewById<MaterialCardView>(R.id.cardResolved)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_complaints)
            selectComplaintsPage(2)
        }

        findViewById<MaterialCardView>(R.id.cardHighPriority)?.setOnClickListener {
            navigateToTab(R.id.nav_vao_complaints)
            selectComplaintsPage(0)
        }

        findViewById<ImageView>(R.id.btnVaoSettings)?.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<ImageView>(R.id.btnVaoNotifications)?.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        refreshNotificationBadge()

        // ---- Drawer wiring (VAO Portal) ----
        val session = SessionManager(this)
        findViewById<TextView>(R.id.tvVaoDrawerName)?.text =
            session.getCitizenName() ?: "VAO Sharma"

        val menuDashboard = findViewById<View>(R.id.vaoMenuDashboard)
        val menuCitizenApprovals = findViewById<View>(R.id.vaoMenuCitizenApprovals)
        val menuComplaints = findViewById<View>(R.id.vaoMenuComplaints)
        val menuWorkers = findViewById<View>(R.id.vaoMenuWorkers)
        val menuReports = findViewById<View>(R.id.vaoMenuReports)
        val menuAssignWorker = findViewById<View>(R.id.vaoMenuAssignWorker)
        val menuWorkerManagement = findViewById<View>(R.id.vaoMenuWorkerManagement)
        val menuProfile = findViewById<View>(R.id.vaoMenuProfile)
        val menuSettings = findViewById<View>(R.id.vaoMenuSettings)
        val menuHelpFaq = findViewById<View>(R.id.vaoMenuHelpFaq)
        val menuContactSupport = findViewById<View>(R.id.vaoMenuContactSupport)
        val menuAboutUs = findViewById<View>(R.id.vaoMenuAboutUs)

        fun setupDrawerItem(item: View?, title: String, iconRes: Int) {
            if (item == null) return
            item.findViewById<TextView>(R.id.item_text)?.text = title
            item.findViewById<ImageView>(R.id.item_icon)?.setImageResource(iconRes)
        }

        setupDrawerItem(menuDashboard, "Dashboard", R.drawable.ic_home)
        setupDrawerItem(menuCitizenApprovals, "Citizen Approvals", R.drawable.ic_user)
        setupDrawerItem(menuComplaints, "Complaints", R.drawable.ic_file_text)
        setupDrawerItem(menuWorkers, "Workers", R.drawable.ic_user)
        setupDrawerItem(menuReports, "Reports", R.drawable.ic_book)
        setupDrawerItem(menuAssignWorker, "Assign Worker", R.drawable.ic_plus)
        setupDrawerItem(menuWorkerManagement, "Worker Management", R.drawable.ic_user)
        setupDrawerItem(menuProfile, "Profile", R.drawable.ic_user)
        setupDrawerItem(menuSettings, "Settings", R.drawable.ic_settings)
        setupDrawerItem(menuHelpFaq, "Help & FAQs", R.drawable.ic_help_circle)
        setupDrawerItem(menuContactSupport, "Contact Support", R.drawable.ic_email)
        setupDrawerItem(menuAboutUs, "About Us", R.drawable.ic_info)

        val selectableIds = listOf(
            R.id.vaoMenuDashboard,
            R.id.vaoMenuCitizenApprovals,
            R.id.vaoMenuComplaints,
            R.id.vaoMenuWorkers,
            R.id.vaoMenuReports,
            R.id.vaoMenuAssignWorker,
            R.id.vaoMenuWorkerManagement,
            R.id.vaoMenuProfile,
            R.id.vaoMenuSettings,
            R.id.vaoMenuHelpFaq,
            R.id.vaoMenuContactSupport,
            R.id.vaoMenuAboutUs,
        )

        fun selectDrawer(selected: View?) {
            selectableIds.forEach { id ->
                findViewById<View>(id)?.isSelected = false
            }
            selected?.isSelected = true
        }

        fun comingSoon() {
            Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show()
        }

        // Default selected: Dashboard
        selectDrawer(menuDashboard)

        showPortalTab(R.id.nav_vao_home, pushToHistory = false)

        menuDashboard?.setOnClickListener {
            selectDrawer(menuDashboard)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_vao_home)
        }
        menuCitizenApprovals?.setOnClickListener {
            selectDrawer(menuCitizenApprovals)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_vao_citizens)
        }
        menuComplaints?.setOnClickListener {
            selectDrawer(menuComplaints)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_vao_complaints)
        }
        menuWorkers?.setOnClickListener {
            selectDrawer(menuWorkers)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_vao_workers)
        }
        menuAssignWorker?.setOnClickListener {
            selectDrawer(menuAssignWorker)
            startActivity(Intent(this, VaoAssignWorkerActivity::class.java))
            drawerLayout.closeDrawer(GravityCompat.START)
        }
        menuWorkerManagement?.setOnClickListener {
            selectDrawer(menuWorkerManagement)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_vao_workers)
        }
        menuProfile?.setOnClickListener {
            selectDrawer(menuProfile)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_vao_profile)
        }
        menuSettings?.setOnClickListener {
            selectDrawer(menuSettings)
            startActivity(Intent(this, SettingsActivity::class.java))
            drawerLayout.closeDrawer(GravityCompat.START)
        }

        menuReports?.setOnClickListener { selectDrawer(menuReports); comingSoon() }
        menuHelpFaq?.setOnClickListener { selectDrawer(menuHelpFaq); comingSoon() }
        menuContactSupport?.setOnClickListener { selectDrawer(menuContactSupport); comingSoon() }
        menuAboutUs?.setOnClickListener { selectDrawer(menuAboutUs); comingSoon() }

        findViewById<View>(R.id.vaoBtnLogout)?.setOnClickListener {
            performLogout()
        }
    }

    private fun performLogout() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Logout") { _, _ ->
                SessionManager(this).clear()
                val intent = Intent(this, UnifiedLoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        refreshNotificationBadge()
    }

    private fun refreshNotificationBadge() {
        val badge = findViewById<TextView?>(R.id.tvVaoNotificationBadge) ?: return

        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            setBadge(badge, 0)
            return
        }

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getUnreadNotificationCount("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    setBadge(badge, res.body()!!.unreadCount)
                }
            } catch (_: Exception) {
                // ignore
            }
        }
    }

    private fun setBadge(badge: TextView, count: Long) {
        if (count <= 0) {
            badge.visibility = View.GONE
            badge.text = ""
            return
        }

        badge.visibility = View.VISIBLE
        badge.text = if (count > 99) "99+" else count.toString()
    }

    private fun navigateToTab(tabId: Int) {
        if (tabId == currentTabId) return
        tabHistory.addLast(currentTabId)

        val bottomNav = findViewById<BottomNavigationView>(R.id.vaoBottomNav)
        programmaticBottomNavSelection = true
        bottomNav.selectedItemId = tabId
        programmaticBottomNavSelection = false

        showPortalTab(tabId, pushToHistory = false)
    }

    private fun showPortalTab(tabId: Int, pushToHistory: Boolean = false) {
        if (pushToHistory && tabId != currentTabId) {
            tabHistory.addLast(currentTabId)
        }

        currentTabId = tabId

        val home = findViewById<View>(R.id.vaoScroll)
        val citizens = findViewById<View>(R.id.vaoCitizensContent)
        val complaints = findViewById<View>(R.id.vaoComplaintsContent)
        val workers = findViewById<View>(R.id.vaoWorkersContent)
        val profile = findViewById<View>(R.id.vaoProfileContent)

        home.visibility = if (tabId == R.id.nav_vao_home) View.VISIBLE else View.GONE
        citizens.visibility = if (tabId == R.id.nav_vao_citizens) View.VISIBLE else View.GONE
        complaints.visibility = if (tabId == R.id.nav_vao_complaints) View.VISIBLE else View.GONE
        workers.visibility = if (tabId == R.id.nav_vao_workers) View.VISIBLE else View.GONE
        profile.visibility = if (tabId == R.id.nav_vao_profile) View.VISIBLE else View.GONE

        val tvTitle = findViewById<TextView>(R.id.tvVaoTitle)
        val tvWelcome = findViewById<TextView>(R.id.tvVaoWelcome)
        val tvSubtitle = findViewById<TextView>(R.id.tvVaoSubtitle)
        val vaoHeader = findViewById<View>(R.id.vaoHeader)
        val ivHeaderImage = findViewById<View>(R.id.ivVaoHeaderImage)
        val vHeaderOverlay = findViewById<View>(R.id.vVaoHeaderOverlay)
        val vHeaderSecondaryBg = findViewById<View>(R.id.vVaoHeaderSecondaryBg)
        val btnMenu = findViewById<View>(R.id.btnVaoMenu)
        val btnBack = findViewById<View>(R.id.btnVaoBack)
        val greetingLayout = findViewById<View>(R.id.vaoGreetingLayout)
        val btnNotifications = findViewById<ImageView>(R.id.btnVaoNotifications)
        val btnSettings = findViewById<ImageView>(R.id.btnVaoSettings)

        val isHome = tabId == R.id.nav_vao_home

        // Toggle Header Height
        val params = vaoHeader.layoutParams
        params.height = if (isHome) dpToPx(200) else dpToPx(90)
        vaoHeader.layoutParams = params

        // Toggle Components
        ivHeaderImage.visibility = if (isHome) View.VISIBLE else View.GONE
        vHeaderOverlay.visibility = if (isHome) View.VISIBLE else View.GONE
        vHeaderSecondaryBg.visibility = if (isHome) View.GONE else View.VISIBLE
        btnMenu.visibility = if (isHome) View.VISIBLE else View.GONE
        btnBack.visibility = if (isHome) View.GONE else View.VISIBLE
        greetingLayout.visibility = if (isHome) View.VISIBLE else View.GONE
        tvTitle.visibility = if (isHome) View.GONE else View.VISIBLE

        // Toggle Icon Tints
        val iconTint = if (isHome) 0xFF1B4332.toInt() else 0xFFFFFFFF.toInt()
        btnNotifications.setColorFilter(iconTint)
        btnSettings.setColorFilter(iconTint)

        if (isHome) {
            tvTitle.text = "VAO Portal"
            tvWelcome.visibility = View.VISIBLE
            tvSubtitle.visibility = View.VISIBLE
        } else {
            tvWelcome.visibility = View.GONE
            tvSubtitle.visibility = View.GONE
            tvTitle.text = when (tabId) {
                R.id.nav_vao_citizens -> "Citizen Approvals"
                R.id.nav_vao_complaints -> "Complaints"
                R.id.nav_vao_workers -> "Workers"
                R.id.nav_vao_profile -> "My Profile"
                else -> "VAO Portal"
            }
        }

        when (tabId) {
            R.id.nav_vao_citizens -> ensureCitizensWired()
            R.id.nav_vao_complaints -> ensureComplaintsWired()
            R.id.nav_vao_workers -> ensureWorkersWired()
            R.id.nav_vao_profile -> ensureProfileWired()
            R.id.nav_vao_home -> ensureHomeWired()
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun ensureHomeWired() {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) return
        if (homeLoading) return
        homeLoading = true
        setGlobalLoading(true)

        val tvTotalComplaints = findViewById<TextView?>(R.id.tvTotalComplaints)
        val tvInProgress = findViewById<TextView?>(R.id.tvInProgress)
        val tvResolved = findViewById<TextView?>(R.id.tvResolved)
        val tvHighPriority = findViewById<TextView?>(R.id.tvHighPriority)

        lifecycleScope.launch {
            try {
                val dashRes = ApiClient.api.getVaoDashboard("Bearer $token")
                if (dashRes.isSuccessful && dashRes.body() != null) {
                    bindHomeDashboard(dashRes.body()!!)
                }

                val complaintsRes = ApiClient.api.getVaoVillageComplaints("Bearer $token")
                if (complaintsRes.isSuccessful && complaintsRes.body() != null) {
                    val complaints = complaintsRes.body()!!

                    val total = complaints.size
                    val inProgress =
                        complaints.count { 
                            val s = it.status?.uppercase()
                            s == "ASSIGNED" || s == "PENDING" || s == "IN_PROGRESS"
                        }
                    val resolved =
                        complaints.count { 
                            val s = it.status?.uppercase()
                            s == "RESOLVED" || s == "VERIFIED" || s == "CLOSED" 
                        }
                    val highPriority = complaints.count { (it.priority ?: 0) >= 4 }

                    tvTotalComplaints?.text = total.toString()
                    tvInProgress?.text = inProgress.toString()
                    tvResolved?.text = resolved.toString()
                    tvHighPriority?.text = highPriority.toString()

                    // Wire up cards for navigation
                    findViewById<View?>(R.id.cardInProgress)?.setOnClickListener {
                        navigateToComplaintsTab(1) // ASSIGNED
                    }
                    findViewById<View?>(R.id.cardResolved)?.setOnClickListener {
                        navigateToComplaintsTab(2) // RESOLVED
                    }
                }
            } catch (_: Exception) {
                // ignore
            } finally {
                homeLoading = false
                setGlobalLoading(false)
            }
        }
    }

    private fun navigateToComplaintsTab(position: Int) {
        val bnv = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.vaoBottomNav)
        bnv.selectedItemId = R.id.nav_vao_complaints
        
        // Use a slight delay to ensure the complaints view is inflated and wired
        lifecycleScope.launch {
            kotlinx.coroutines.delay(100)
            val root = findViewById<View>(R.id.vaoComplaintsContent)
            val viewPager = root.findViewById<androidx.viewpager2.widget.ViewPager2>(R.id.viewPager)
            viewPager.currentItem = position
        }
    }

    private fun bindHomeDashboard(dashboard: VaoDashboardResponse) {
        val name = dashboard.vaoName?.takeIf { it.isNotBlank() }
        if (!name.isNullOrBlank()) {
            findViewById<TextView?>(R.id.tvVaoGreeting)?.text = resolveGreeting()
            findViewById<TextView?>(R.id.tvVaoWelcome)?.text = "Welcome Back, $name"
            findViewById<TextView?>(R.id.tvVaoDrawerName)?.text = name
        }

        findViewById<TextView?>(R.id.tvTotalCitizens)?.text =
            (dashboard.totalCitizens ?: 0L).toString()
        findViewById<TextView?>(R.id.tvPendingApprovals)?.text =
            (dashboard.pendingCitizenApprovals ?: 0L).toString()

        val pendingApps = dashboard.pendingCitizenApprovals ?: 0L
        val pendingComplaints = dashboard.complaintsPending ?: 0L
        findViewById<TextView?>(R.id.tvDashboardOverview)?.text =
            "You have $pendingApps pending approvals\nand $pendingComplaints complaints awaiting action."
    }

    private fun resolveGreeting(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 0..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Good Night"
        }
    }

    private fun selectCitizenTabSafe(tab: CitizenTab) {
        val root = findViewById<View>(R.id.vaoCitizensContent)
        ensureCitizensWired()
        root.findViewById<ViewPager2?>(R.id.viewPager)?.setCurrentItem(tab.ordinal, false)
    }

    private fun selectComplaintsPage(index: Int) {
        val root = findViewById<View>(R.id.vaoComplaintsContent)
        ensureComplaintsWired()
        root.findViewById<ViewPager2?>(R.id.viewPager)?.setCurrentItem(index, false)
    }

    private fun ensureProfileWired() {
        val root = findViewById<View>(R.id.vaoProfileContent)

        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            root.findViewById<TextView>(R.id.tvVaoName)?.text = "VAO"
            return
        }

        if (profileLoading) return
        profileLoading = true
        setGlobalLoading(true)

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getVaoProfile("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    bindProfile(root, res.body()!!)
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            } finally {
                profileLoading = false
                setGlobalLoading(false)
            }
        }
    }

    private fun bindProfile(root: View, profile: VaoProfileResponse) {
        root.findViewById<TextView>(R.id.tvVaoName)?.text =
            profile.fullName?.takeIf { it.isNotBlank() } ?: "VAO"
        root.findViewById<TextView>(R.id.tvVaoRole)?.text = "Village Administrative Officer"

        // Helper to bind fields
        fun bindField(fieldId: Int, label: String, value: String?, iconRes: Int) {
            val field = root.findViewById<View>(fieldId) ?: return
            field.findViewById<TextView>(R.id.tvLabel).text = label
            field.findViewById<TextView>(R.id.tvValue).text = value?.takeIf { it.isNotBlank() } ?: "-"
            field.findViewById<ImageView>(R.id.ivIcon).setImageResource(iconRes)
        }

        bindField(R.id.fieldVaoId, "VAO ID", profile.vaoId, R.drawable.ic_file_text)
        
        val phone = profile.phoneNumber?.takeIf { it.isNotBlank() }
            ?: profile.alternatePhone?.takeIf { it.isNotBlank() }
            ?: "-"
        bindField(R.id.fieldPhone, "Contact Number", phone, R.drawable.ic_plus) // Using plus as placeholder for phone
        
        bindField(R.id.fieldEmail, "Email Address", profile.email, R.drawable.ic_email)
        bindField(R.id.fieldVillage, "Assigned Village", profile.villageName, R.drawable.ic_map_pin)

        val photo = profile.profilePhotoUrl?.takeIf { it.isNotBlank() }
        if (!photo.isNullOrBlank()) {
            val url = resolveMediaUrl(photo)
            currentVaoPhotoUrl = url
            root.findViewById<ImageView?>(R.id.ivVaoProfilePhoto)?.load(url) {
                placeholder(R.drawable.ic_user)
                error(R.drawable.ic_user)
                crossfade(true)
            }
            findViewById<ImageView?>(R.id.ivVaoDrawerPhoto)?.load(url) {
                placeholder(R.drawable.ic_user)
                error(R.drawable.ic_user)
                crossfade(true)
            }
        }

        // Add Email/Phone to Drawer
        findViewById<TextView?>(R.id.tvVaoDrawerEmail)?.text = profile.email ?: "-"
        findViewById<TextView?>(R.id.tvVaoDrawerPhone)?.text = phone

        // Wire Identity Card button
        root.findViewById<View?>(R.id.btnVaoIdentityCard)?.setOnClickListener {
            startActivity(Intent(this, VaoIdCardActivity::class.java))
        }

        // Wire Logout
        root.findViewById<View?>(R.id.btnVaoLogout)?.setOnClickListener {
            performLogout()
        }

        // Wire Zoom
        root.findViewById<ImageView?>(R.id.ivVaoProfilePhoto)?.setOnClickListener {
            showImagePopup(currentVaoPhotoUrl)
        }
        findViewById<ImageView?>(R.id.ivVaoDrawerPhoto)?.setOnClickListener {
            showImagePopup(currentVaoPhotoUrl)
        }
    }

    fun showImagePopup(imageUrl: String?) {
        val url = imageUrl ?: currentVaoPhotoUrl
        if (url.isNullOrBlank()) return
        val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_full_image)
        dialog.findViewById<ImageView>(R.id.fullImage)?.let { img ->
            img.load(url) {
                placeholder(R.drawable.ic_user)
                error(R.drawable.ic_user)
                crossfade(true)
            }
            img.setOnClickListener { dialog.dismiss() }
        }
        dialog.show()
    }

    private fun resolveMediaUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed

        val base = ApiClient.getCurrentBaseUrl()
        val noLeadingSlash = trimmed.removePrefix("/")
        return base + noLeadingSlash
    }

    private fun ensureWorkersWired() {
        val root = findViewById<View>(R.id.vaoWorkersContent)
        val rv = root.findViewById<RecyclerView>(R.id.rvWorkers)
        if (rv.adapter == null) {
            rv.layoutManager = LinearLayoutManager(this)
            rv.adapter = VaoWorkerAdapter()
        }

        val adapter = rv.adapter as VaoWorkerAdapter

        val etSearch = root.findViewById<EditText>(R.id.etSearch)
        val tabs = root.findViewById<TabLayout>(R.id.tabWorkerStatus)

        fun applyFilters() {
            val tabPos = tabs.selectedTabPosition.takeIf { it >= 0 } ?: 0

            val filtered = when (tabPos) {
                1 -> workersAll.filter { it.status == VaoWorkerUiModel.Status.ACTIVE }
                2 -> workersAll.filter { it.status == VaoWorkerUiModel.Status.ON_LEAVE }
                else -> workersAll
            }

            adapter.submit(filtered)
        }
        if (tabs.tag != "wired") {
            tabs.tag = "wired"
            tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) {
                    applyFilters()
                }

                override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
                override fun onTabReselected(tab: TabLayout.Tab?) = Unit
            })

        }

        if (workersAll.isEmpty()) {
            loadWorkersAndApply(root, ::applyFilters)
        } else {
            applyFilters()
        }

        root.findViewById<FloatingActionButton>(R.id.fabAddWorker)?.setOnClickListener {
            showAddWorkerDialog {
                loadWorkersAndApply(root, ::applyFilters)
            }
        }
    }

    private fun showAddWorkerDialog(onSuccess: () -> Unit) {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            toast("Please login as VAO")
            return
        }

        lifecycleScope.launch {
            try {
                val areasRes = ApiClient.api.getVaoAreas("Bearer $token")
                if (!areasRes.isSuccessful || areasRes.body().isNullOrEmpty()) {
                    toast(ApiErrorParser.message(areasRes))
                    return@launch
                }

                val areas = areasRes.body()!!
                val dialogView = LayoutInflater.from(this@VaoDashboardActivity)
                    .inflate(R.layout.dialog_add_worker, null, false)

                val etName = dialogView.findViewById<EditText>(R.id.etWorkerName)
                val etEmail = dialogView.findViewById<EditText>(R.id.etWorkerEmail)
                val etPhone = dialogView.findViewById<EditText>(R.id.etWorkerPhone)
                val etArea = dialogView.findViewById<AutoCompleteTextView>(R.id.etWorkerArea)

                val labels = areas.map { it.name }
                etArea.setAdapter(
                    ArrayAdapter(
                        this@VaoDashboardActivity,
                        android.R.layout.simple_list_item_1,
                        labels,
                    )
                )
                if (labels.isNotEmpty()) etArea.setText(labels.first(), false)

                AlertDialog.Builder(this@VaoDashboardActivity)
                    .setTitle("Add Worker")
                    .setView(dialogView)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Create", null)
                    .create()
                    .also { dialog ->
                        dialog.setOnShowListener {
                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                                val name = etName.text?.toString()?.trim().orEmpty()
                                val email = etEmail.text?.toString()?.trim().orEmpty()
                                val phone = etPhone.text?.toString()?.trim().orEmpty()
                                val areaName = etArea.text?.toString()?.trim().orEmpty()

                                val area = areas.firstOrNull { it.name == areaName }

                                if (name.isBlank() || email.isBlank() || phone.isBlank() || area == null) {
                                    toast("Fill all fields correctly")
                                    return@setOnClickListener
                                }

                                lifecycleScope.launch {
                                    try {
                                        val createRes = ApiClient.api.provisionWorker(
                                            authorization = "Bearer $token",
                                            request = WorkerProvisionRequest(
                                                name = name,
                                                email = email,
                                                phoneNumber = phone,
                                                areaId = area.id,
                                            ),
                                        )

                                        if (createRes.isSuccessful) {
                                            workersAll = emptyList()
                                            onSuccess()
                                            toast("Worker added. Activation key sent to worker email.")
                                            dialog.dismiss()
                                        } else {
                                            toast(ApiErrorParser.message(createRes))
                                        }
                                    } catch (e: Exception) {
                                        toast(e.message ?: "Network error")
                                    }
                                }
                            }
                        }
                        dialog.show()
                    }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun loadWorkersAndApply(root: View, onDone: () -> Unit) {
        if (workersLoading) return

        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) return

        workersLoading = true
        setGlobalLoading(true)

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getVaoWorkersForVillage("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    workersAll = res.body()!!.map { toWorkerUi(it) }
                    onDone()
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            } finally {
                workersLoading = false
                setGlobalLoading(false)
            }
        }
    }

    private fun toWorkerUi(w: WorkerSummaryResponse): VaoWorkerUiModel {
        val status = if (w.status == "ACTIVE") {
            VaoWorkerUiModel.Status.ACTIVE
        } else {
            VaoWorkerUiModel.Status.ON_LEAVE
        }

        val id = w.workerId.takeIf { it.isNotBlank() } ?: ""
        return VaoWorkerUiModel(
            name = w.name,
            currentTaskId = if (id.startsWith("#")) id else "#$id",
            inQueue = 0,
            status = status
        )
    }

    private fun ensureComplaintsWired() {
        val root = findViewById<View>(R.id.vaoComplaintsContent)
        val tabLayout = root.findViewById<TabLayout>(R.id.tabLayout)
        val viewPager = root.findViewById<ViewPager2>(R.id.viewPager)

        if (viewPager.adapter == null) {
            viewPager.adapter = object : FragmentStateAdapter(this) {
                override fun getItemCount(): Int = 3

                override fun createFragment(position: Int) = when (position) {
                    0 -> VaoComplaintsListFragment.newInstance(VaoComplaintsListFragment.TabType.NEW)
                    1 -> VaoComplaintsListFragment.newInstance(VaoComplaintsListFragment.TabType.ASSIGNED)
                    else -> VaoComplaintsListFragment.newInstance(VaoComplaintsListFragment.TabType.RESOLVED)
                }
            }
            viewPager.isUserInputEnabled = true

            complaintsMediator?.detach()
            complaintsMediator = TabLayoutMediator(tabLayout, viewPager) { tab, position ->
                tab.text = when (position) {
                    0 -> "New"
                    1 -> "Work in Progress"
                    else -> "Resolved"
                }
            }.also { it.attach() }
        }

    }

    private fun ensureCitizensWired() {
        val root = findViewById<View>(R.id.vaoCitizensContent)
        val tabLayout = root.findViewById<TabLayout>(R.id.tabLayout)
        val viewPager = root.findViewById<ViewPager2>(R.id.viewPager)

        if (viewPager.adapter == null) {
            viewPager.adapter = object : FragmentStateAdapter(this) {
                override fun getItemCount(): Int = 3

                override fun createFragment(position: Int) = when (position) {
                    0 -> com.example.ro.vao.VaoCitizenListFragment.newInstance(com.example.ro.vao.VaoCitizenListFragment.TabType.PENDING)
                    1 -> com.example.ro.vao.VaoCitizenListFragment.newInstance(com.example.ro.vao.VaoCitizenListFragment.TabType.APPROVED)
                    else -> com.example.ro.vao.VaoCitizenListFragment.newInstance(com.example.ro.vao.VaoCitizenListFragment.TabType.REJECTED)
                }
            }
        }
        viewPager.isUserInputEnabled = true

        citizensMediator?.detach()
        citizensMediator = TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Pending"
                1 -> "Approved"
                else -> "Rejected"
            }
        }.also { it.attach() }

        refreshCitizenStats(root)
    }

    fun updateCitizenTabCount(type: com.example.ro.vao.VaoCitizenListFragment.TabType, count: Int) {
        val root = findViewById<View>(R.id.vaoCitizensContent) ?: return
        val tabLayout = root.findViewById<TabLayout>(R.id.tabLayout) ?: return
        val index = when (type) {
            com.example.ro.vao.VaoCitizenListFragment.TabType.PENDING -> 0
            com.example.ro.vao.VaoCitizenListFragment.TabType.APPROVED -> 1
            com.example.ro.vao.VaoCitizenListFragment.TabType.REJECTED -> 2
        }
        val label = when (index) {
            0 -> "Pending ($count)"
            1 -> "Approved ($count)"
            else -> "Rejected ($count)"
        }
        tabLayout.getTabAt(index)?.text = label
    }

    private fun refreshCitizenStats(root: View) {
        val token = SessionManager(this).getAccessToken() ?: return
        val tabLayout = root.findViewById<TabLayout>(R.id.tabLayout)

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getVaoCitizenStats("Bearer $token")
                if (!res.isSuccessful || res.body() == null) return@launch

                val stats = res.body()!!
                val pending = stats["pendingApprovals"] ?: 0L
                val approved = stats["approvedCitizens"] ?: stats["activeCitizens"] ?: 0L
                val rejected = stats["rejectedCitizens"] ?: 0L

                tabLayout.getTabAt(0)?.text = "Pending ($pending)"
                tabLayout.getTabAt(1)?.text = "Approved ($approved)"
                tabLayout.getTabAt(2)?.text = "Rejected ($rejected)"

                // Also update Home Dashboard live if visible
                findViewById<TextView?>(R.id.tvTotalCitizens)?.text = (approved + pending + rejected).toString()
                findViewById<TextView?>(R.id.tvPendingApprovals)?.text = pending.toString()
            } catch (_: Exception) {
                // ignore
            }
        }
    }

    private fun decideCitizen(citizen: VaoCitizenSummaryResponse, decision: VaoCitizenDecision) {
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
                    val root = findViewById<View>(R.id.vaoCitizensContent)
                    refreshCitizenStats(root)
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