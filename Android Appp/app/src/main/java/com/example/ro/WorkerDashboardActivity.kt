package com.example.ro

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.Window
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.ro.api.ApiClient
import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import kotlinx.coroutines.launch
import com.google.android.material.bottomnavigation.BottomNavigationView

class WorkerDashboardActivity : AppCompatActivity() {

    private var currentTabId: Int = R.id.nav_worker_home
    private val tabHistory: ArrayDeque<Int> = ArrayDeque()
    private var programmaticSelection: Boolean = false
    private var currentDrawerPhotoUrl: String? = null
    
    fun setGlobalLoading(isVisible: Boolean) {
        findViewById<View>(R.id.workerGlobalProgress)?.visibility = if (isVisible) View.VISIBLE else View.GONE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_worker_dashboard)

        val drawerLayout = findViewById<DrawerLayout>(R.id.workerDrawerLayout)
        val bottomNav = findViewById<BottomNavigationView>(R.id.workerBottomNav)

        setupDrawer(drawerLayout)
        refreshWorkerDrawerHeader()

        findViewById<ImageView>(R.id.btnWorkerMenu)?.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        findViewById<ImageView>(R.id.btnWorkerNotifications)?.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        findViewById<ImageView>(R.id.btnWorkerSettings)?.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        bottomNav.selectedItemId = currentTabId
        bottomNav.setOnItemSelectedListener { item ->
            if (programmaticSelection) return@setOnItemSelectedListener true
            if (item.itemId == currentTabId) return@setOnItemSelectedListener true

            tabHistory.addLast(currentTabId)
            showTab(item.itemId)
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

                    if (supportFragmentManager.backStackEntryCount > 0) {
                        supportFragmentManager.popBackStack()
                        val previous = if (tabHistory.isEmpty()) R.id.nav_worker_home else tabHistory.removeLast()
                        programmaticSelection = true
                        bottomNav.selectedItemId = previous
                        programmaticSelection = false
                        showTab(previous, pushToHistory = false)
                        return
                    }

                    val previous = if (tabHistory.isEmpty()) null else tabHistory.removeLast()
                    if (previous != null) {
                        programmaticSelection = true
                        bottomNav.selectedItemId = previous
                        programmaticSelection = false
                        showTab(previous, pushToHistory = false)
                    } else {
                        finish()
                    }
                }
            }
        )

        showTab(R.id.nav_worker_home, pushToHistory = false)
    }

    fun openDrawer() {
        findViewById<DrawerLayout>(R.id.workerDrawerLayout)?.openDrawer(GravityCompat.START)
    }

    fun navigateToTab(tabId: Int) {
        if (tabId == currentTabId) return

        tabHistory.addLast(currentTabId)

        val bottomNav = findViewById<BottomNavigationView>(R.id.workerBottomNav)
        programmaticSelection = true
        bottomNav.selectedItemId = tabId
        programmaticSelection = false

        showTab(tabId, pushToHistory = false)
    }

    fun updateDrawerName(name: String) {
        val normalized = name.trim().ifBlank { "Worker" }
        findViewById<TextView>(R.id.tvWorkerDrawerName)?.text = normalized
    }

    fun updateDrawerPhoto(photoUrl: String?) {
        currentDrawerPhotoUrl = photoUrl
        val photoView = findViewById<ImageView>(R.id.ivWorkerDrawerProfile) ?: return
        if (photoUrl.isNullOrBlank()) {
            photoView.setImageResource(R.drawable.ic_user)
            return
        }
        photoView.load(photoUrl) {
            placeholder(R.drawable.ic_user)
            error(R.drawable.ic_user)
            crossfade(true)
        }
    }

    fun showImagePopup(imageUrl: String?) {
        val url = imageUrl ?: currentDrawerPhotoUrl
        if (url.isNullOrBlank()) return
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_full_image)
        dialog.findViewById<ImageView>(R.id.fullImage)?.apply {
            load(url) {
                placeholder(R.drawable.ic_user)
                error(R.drawable.ic_user)
                crossfade(true)
            }
            setOnClickListener { dialog.dismiss() }
        }
        dialog.show()
    }


    fun navigateToTasks(status: String? = null) {
        if (currentTabId != R.id.nav_worker_tasks) {
            tabHistory.addLast(currentTabId)
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.workerBottomNav)
        programmaticSelection = true
        bottomNav.selectedItemId = R.id.nav_worker_tasks
        programmaticSelection = false

        currentTabId = R.id.nav_worker_tasks
        updateHeaderForTab(R.id.nav_worker_tasks)
        supportFragmentManager.beginTransaction()
            .replace(R.id.workerFragmentContainer, WorkerTasksFragment.newInstance(status))
            .commit()
    }

    fun openScanWaste() {
        tabHistory.addLast(currentTabId)
        currentTabId = 0
        updateHeaderForTab(0)
        supportFragmentManager.beginTransaction()
            .replace(R.id.workerFragmentContainer, WorkerScanWasteFragment())
            .addToBackStack("worker_scan")
            .commit()
    }

    private fun showTab(tabId: Int, pushToHistory: Boolean = false) {
        if (pushToHistory && tabId != currentTabId) {
            tabHistory.addLast(currentTabId)
        }

        currentTabId = tabId

        val fragment: Fragment = when (tabId) {
            R.id.nav_worker_tasks -> WorkerTasksFragment()
            R.id.nav_worker_profile -> WorkerProfileFragment()
            else -> WorkerHomeFragment()
        }

        updateHeaderForTab(tabId)

        supportFragmentManager.beginTransaction()
            .replace(R.id.workerFragmentContainer, fragment)
            .commit()
    }

    private fun setupDrawer(drawerLayout: DrawerLayout) {
        val session = SessionManager(this)
        findViewById<TextView>(R.id.tvWorkerDrawerName)?.text =
            session.getCitizenName()?.takeIf { it.isNotBlank() } ?: "Worker"

        // Tap drawer avatar to see full-screen photo
        findViewById<ImageView>(R.id.ivWorkerDrawerProfile)?.setOnClickListener {
            showImagePopup(currentDrawerPhotoUrl)
        }
        
        val menuHome = findViewById<View>(R.id.workerMenuHome)
        val menuTasks = findViewById<View>(R.id.workerMenuTasks)
        val menuProfile = findViewById<View>(R.id.workerMenuProfile)
        val menuSettings = findViewById<View>(R.id.workerMenuSettings)

        setupDrawerItem(menuHome, "Dashboard", R.drawable.ic_home)
        setupDrawerItem(menuTasks, "My Tasks", R.drawable.ic_file_text)
        setupDrawerItem(menuProfile, "Profile", R.drawable.ic_user)
        setupDrawerItem(menuSettings, "Settings", R.drawable.ic_settings)

        val selectableIds = listOf(
            R.id.workerMenuHome,
            R.id.workerMenuTasks,
            R.id.workerMenuProfile,
            R.id.workerMenuSettings,
        )

        fun selectDrawer(selected: View?) {
            selectableIds.forEach { id ->
                findViewById<View>(id)?.isSelected = false
            }
            selected?.isSelected = true
        }

        selectDrawer(menuHome)

        menuHome?.setOnClickListener {
            selectDrawer(menuHome)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_worker_home)
        }
        menuTasks?.setOnClickListener {
            selectDrawer(menuTasks)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_worker_tasks)
        }
        menuProfile?.setOnClickListener {
            selectDrawer(menuProfile)
            drawerLayout.closeDrawer(GravityCompat.START)
            navigateToTab(R.id.nav_worker_profile)
        }
        menuSettings?.setOnClickListener {
            selectDrawer(menuSettings)
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<View>(R.id.workerBtnLogout)?.setOnClickListener {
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
    }

    private fun refreshWorkerDrawerHeader() {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getWorkerProfile("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val profile = res.body()!!
                    val name = listOfNotNull(profile.firstName, profile.lastName)
                        .joinToString(" ")
                        .trim()
                        .ifBlank { "Worker" }
                    updateDrawerName(name)
                    updateDrawerPhoto(profile.profilePhotoUrl)
                    
                    findViewById<TextView>(R.id.tvWorkerGreeting)?.text = resolveGreeting()
                    findViewById<TextView>(R.id.tvWorkerWelcome)?.text = "Welcome back, $name"
                }
            } catch (_: Exception) {
                // Keep cached drawer values if profile refresh fails.
            }
        }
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

    private fun setupDrawerItem(item: View?, title: String, iconRes: Int) {
        if (item == null) return
        item.findViewById<TextView>(R.id.item_text)?.text = title
        item.findViewById<ImageView>(R.id.item_icon)?.setImageResource(iconRes)
    }

    fun updateHeaderForTab(tabId: Int) {
        val header = findViewById<ConstraintLayout>(R.id.workerHeader) ?: return
        val imgHeader = findViewById<ImageView>(R.id.ivWorkerHeaderImage)
        val vOverlay = findViewById<View>(R.id.vWorkerHeaderOverlay)
        val vSecondaryBg = findViewById<View>(R.id.vWorkerHeaderSecondaryBg)
        val greetingLayout = findViewById<LinearLayout>(R.id.workerGreetingLayout)
        val btnMenu = findViewById<ImageView>(R.id.btnWorkerMenu)
        val btnBack = findViewById<ImageView>(R.id.btnWorkerBack)
        val tvTitle = findViewById<TextView>(R.id.tvWorkerTitle)
        val btnNotifications = findViewById<ImageView>(R.id.btnWorkerNotifications)
        val btnSettings = findViewById<ImageView>(R.id.btnWorkerSettings)

        if (tabId == R.id.nav_worker_home) {
            header.layoutParams.height = resources.getDimensionPixelSize(R.dimen.header_height_large)
            imgHeader.visibility = View.VISIBLE
            vOverlay.visibility = View.VISIBLE
            vSecondaryBg.visibility = View.GONE
            greetingLayout.visibility = View.VISIBLE
            btnMenu.visibility = View.VISIBLE
            btnBack.visibility = View.GONE
            tvTitle.visibility = View.GONE
            
            btnMenu.imageTintList = ColorStateList.valueOf(Color.parseColor("#1B4332"))
            btnNotifications.imageTintList = ColorStateList.valueOf(Color.WHITE)
            btnSettings.imageTintList = ColorStateList.valueOf(Color.WHITE)
        } else {
            header.layoutParams.height = resources.getDimensionPixelSize(R.dimen.header_height_small)
            imgHeader.visibility = View.GONE
            vOverlay.visibility = View.GONE
            vSecondaryBg.visibility = View.VISIBLE
            greetingLayout.visibility = View.GONE
            btnMenu.visibility = View.GONE
            btnBack.visibility = View.VISIBLE
            tvTitle.visibility = View.VISIBLE
            
            tvTitle.text = when (tabId) {
                R.id.nav_worker_tasks -> "My Tasks"
                R.id.nav_worker_profile -> "My Profile"
                else -> "Worker Portal"
            }
            
            btnBack.imageTintList = ColorStateList.valueOf(Color.WHITE)
            btnNotifications.imageTintList = ColorStateList.valueOf(Color.WHITE)
            btnSettings.imageTintList = ColorStateList.valueOf(Color.WHITE)
        }
        header.requestLayout()
    }
}
