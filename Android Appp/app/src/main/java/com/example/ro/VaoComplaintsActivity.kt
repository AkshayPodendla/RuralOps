package com.example.ro

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.ro.vao.VaoComplaintsListFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class VaoComplaintsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vao_complaints)

        findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)
        val viewPager = findViewById<ViewPager2>(R.id.viewPager)

        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = 3

            override fun createFragment(position: Int) = when (position) {
                0 -> VaoComplaintsListFragment.newInstance(VaoComplaintsListFragment.TabType.NEW)
                1 -> VaoComplaintsListFragment.newInstance(VaoComplaintsListFragment.TabType.ASSIGNED)
                else -> VaoComplaintsListFragment.newInstance(VaoComplaintsListFragment.TabType.RESOLVED)
            }
        }

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "New"
                1 -> "Work in Progress"
                else -> "Resolved"
            }
        }.attach()

        setupVaoBottomNav(R.id.nav_vao_complaints)
    }
}
