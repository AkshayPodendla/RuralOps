package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import com.example.ro.api.ApiClient
import com.google.android.material.bottomnavigation.BottomNavigationView
import coil.load
import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var bottomNav: BottomNavigationView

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

    fun setGlobalLoading(isVisible: Boolean) {
        findViewById<View>(R.id.citizenGlobalProgress)?.visibility = if (isVisible) View.VISIBLE else View.GONE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply saved theme across the whole Citizen portal
        val settings = SettingsManager(this)
        AppCompatDelegate.setDefaultNightMode(settings.getThemeMode().toNightMode())

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawerLayout)
        bottomNav = findViewById(R.id.bottomNav)

        // Set default fragment to Home on launch
        if (savedInstanceState == null) {
            replaceFragment(HomeFragment(), false)
        }

        initializeDrawerItems()
        setupBottomNav()
        setupDrawerClicks()
        refreshDrawerHeader()

        findViewById<View>(R.id.btnMenu)?.setOnClickListener {
            openDrawer()
        }
        findViewById<View>(R.id.btnBack)?.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    // 🔥 Fixes the "All Home" issue by setting icons/text for each included layout
    private fun initializeDrawerItems() {
        setupItem(R.id.menuHome, "Home", R.drawable.ic_home)
        setupItem(R.id.menuComplaints, "My Complaints", R.drawable.ic_file_text)
        setupItem(R.id.menuClassify, "Classify Waste", R.drawable.ic_camera)
        setupItem(R.id.menuRegister, "Register Complaint", R.drawable.ic_file_text)
        setupItem(R.id.menuAwareness, "Awareness", R.drawable.ic_book)
        setupItem(R.id.menuProfile, "Profile", R.drawable.ic_user)
        setupItem(R.id.menuReports, "Reports", R.drawable.ic_book)
        setupItem(R.id.menuSettings, "Settings", R.drawable.ic_settings)
    }

    private fun setupItem(viewId: Int, title: String, iconRes: Int) {
        val itemView = findViewById<View>(viewId)
        itemView.findViewById<TextView>(R.id.item_text).text = title
        itemView.findViewById<ImageView>(R.id.item_icon).setImageResource(iconRes)
    }

    fun openDrawer() {
        refreshDrawerHeader()
        drawerLayout.openDrawer(GravityCompat.START)
    }

    fun refreshDrawerHeader() {
        val nameView = findViewById<TextView>(R.id.tvDrawerName)
        val photoView = findViewById<ImageView>(R.id.ivDrawerProfile)
        
        val greetingMain = findViewById<TextView>(R.id.tvGreetingMain)
        val welcomeView = findViewById<TextView>(R.id.tvWelcome)
        
        val name = SessionManager(this).getCitizenName() ?: "User"
        nameView.text = name
        
        val greeting = resolveGreeting()
        greetingMain?.text = greeting
        welcomeView?.text = "Welcome back, $name"

        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) return

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getCitizenProfile("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val p = res.body()!!
                    val full = listOfNotNull(p.firstName, p.lastName).joinToString(" ").trim()
                    if (full.isNotBlank()) {
                        nameView.text = full
                        welcomeView?.text = "Welcome back, $full"
                        SessionManager(this@MainActivity).saveCitizenName(full)
                    }

                    val url = p.profilePhotoUrl
                    if (!url.isNullOrBlank()) {
                        photoView.load(url) {
                            crossfade(true)
                            placeholder(R.drawable.ic_user)
                            error(R.drawable.ic_user)
                        }
                        photoView.setOnClickListener {
                            showImagePopup(url)
                        }
                    }
                }
            } catch (_: Exception) {
                // ignore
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

    private fun closeDrawer() {
        drawerLayout.closeDrawer(GravityCompat.START)
    }

    // 🔥 Bottom Navigation Logic
    private fun setupBottomNav() {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> replaceFragment(HomeFragment(), tabId = R.id.nav_home)
                R.id.nav_complaints -> replaceFragment(ComplaintsFragment(), tabId = R.id.nav_complaints)
                R.id.nav_scan -> replaceFragment(ClassifyFragment(), tabId = R.id.nav_scan)
                R.id.nav_awareness -> replaceFragment(AwarenessFragment(), tabId = R.id.nav_awareness)
                R.id.nav_profile -> replaceFragment(ProfileFragment(), tabId = R.id.nav_profile)
            }
            true
        }
    }

    // 🔥 Side Drawer Click Logic
    private fun setupDrawerClicks() {
        val menuHome = findViewById<View>(R.id.menuHome)
        val menuComplaints = findViewById<View>(R.id.menuComplaints)
        val menuClassify = findViewById<View>(R.id.menuClassify)
        val menuRegister = findViewById<View>(R.id.menuRegister)
        val menuAwareness = findViewById<View>(R.id.menuAwareness)
        val menuProfile = findViewById<View>(R.id.menuProfile)
        val menuReports = findViewById<View>(R.id.menuReports)
        val menuSettings = findViewById<View>(R.id.menuSettings)
        val btnLogout = findViewById<View>(R.id.btnLogout)
        val profileEdit = findViewById<View>(R.id.profileEdit)



        menuHome.setOnClickListener { selectMenu(it); replaceFragment(HomeFragment(), tabId = R.id.nav_home) }
        menuComplaints.setOnClickListener { selectMenu(it); replaceFragment(ComplaintsFragment(), tabId = R.id.nav_complaints) }
        menuClassify.setOnClickListener { selectMenu(it); replaceFragment(ClassifyFragment(), tabId = R.id.nav_scan) }
        menuRegister.setOnClickListener { selectMenu(it); replaceFragment(AddComplaintFragment(), tabId = R.id.nav_scan) }
        menuAwareness.setOnClickListener { selectMenu(it); replaceFragment(AwarenessFragment(), tabId = R.id.nav_awareness) }

        // --- Updated to point to EditProfileFragment ---
        menuProfile.setOnClickListener { selectMenu(it); replaceFragment(ProfileFragment(), tabId = R.id.nav_profile) }
        profileEdit.setOnClickListener { selectMenu(it); replaceFragment(EditProfileFragment(), tabId = R.id.nav_profile) }

        menuReports.setOnClickListener {
            selectMenu(it)
            android.widget.Toast.makeText(this, "Reports (coming soon)", android.widget.Toast.LENGTH_SHORT).show()
            closeDrawer()
        }

        menuSettings.setOnClickListener {
            selectMenu(it)
            startActivity(Intent(this, SettingsActivity::class.java))
            closeDrawer()
        }



        btnLogout.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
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

    /**
     * Replaces the current fragment.
     * @param addToBackStack Set to true (default) so the back button works correctly.
     */
    fun replaceFragment(fragment: Fragment, addToBackStack: Boolean = true, tabId: Int = R.id.nav_home) {
        val transaction = supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.fragment_container, fragment)

        if (addToBackStack) {
            transaction.addToBackStack(null)
        }

        transaction.commit()
        updateHeaderForTab(tabId)
        closeDrawer()
    }

    fun updateHeaderForTab(tabId: Int) {
        val header = findViewById<ConstraintLayout>(R.id.citizenHeader) ?: return
        val imgHeader = findViewById<ImageView>(R.id.ivHeaderImage)
        val vOverlay = findViewById<View>(R.id.vHeaderOverlay)
        val vSecondaryBg = findViewById<View>(R.id.vHeaderSecondaryBg)
        val greetingLayout = findViewById<LinearLayout>(R.id.greetingLayout)
        val btnMenu = findViewById<ImageView>(R.id.btnMenu)
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        val btnNotifications = findViewById<ImageView>(R.id.btnNotifications)
        val btnSettings = findViewById<ImageView>(R.id.btnSettings)

        if (tabId == R.id.nav_home) {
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
                R.id.nav_complaints -> "My Complaints"
                R.id.nav_scan -> "Classify Waste"
                R.id.nav_awareness -> "Awareness"
                R.id.nav_profile -> "My Profile"
                else -> "RuralOps"
            }
            
            btnBack.imageTintList = ColorStateList.valueOf(Color.WHITE)
            btnNotifications.imageTintList = ColorStateList.valueOf(Color.WHITE)
            btnSettings.imageTintList = ColorStateList.valueOf(Color.WHITE)
        }
        header.requestLayout()
    }

    // 🔥 Handles the green highlight background in the side drawer
    private fun selectMenu(selected: View) {
        val menuIds = listOf(
            R.id.menuHome, R.id.menuComplaints, R.id.menuClassify,
            R.id.menuRegister, R.id.menuAwareness, R.id.menuProfile,
            R.id.menuReports, R.id.menuSettings
        )
        menuIds.forEach { id ->
            findViewById<View>(id).isSelected = false
        }
        selected.isSelected = true
    }
}
