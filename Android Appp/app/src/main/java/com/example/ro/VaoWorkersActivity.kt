package com.example.ro

import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.vao.VaoWorkerAdapter
import com.example.ro.vao.VaoWorkerUiModel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout

class VaoWorkersActivity : AppCompatActivity() {

    private val allWorkers: List<VaoWorkerUiModel> = listOf(
        VaoWorkerUiModel("Mark Wilson", "#PT0711", 6, VaoWorkerUiModel.Status.ACTIVE),
        VaoWorkerUiModel("Sara James", "#PT0722", 0, VaoWorkerUiModel.Status.ON_LEAVE),
        VaoWorkerUiModel("Rahul Kumar", "#PT0101", 2, VaoWorkerUiModel.Status.ACTIVE),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_worker_page_in_vao)

        findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val rv = findViewById<RecyclerView>(R.id.rvWorkers)
        rv.layoutManager = LinearLayoutManager(this)
        val adapter = VaoWorkerAdapter()
        rv.adapter = adapter

        val tabs = findViewById<TabLayout>(R.id.tabWorkerStatus)
        fun applyFilter(position: Int) {
            val filtered = when (position) {
                1 -> allWorkers.filter { it.status == VaoWorkerUiModel.Status.ACTIVE }
                2 -> allWorkers.filter { it.status == VaoWorkerUiModel.Status.ON_LEAVE }
                else -> allWorkers
            }
            adapter.submit(filtered)
        }

        applyFilter(0)
        tabs?.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                applyFilter(tab.position)
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })

        findViewById<FloatingActionButton>(R.id.fabAddWorker)?.setOnClickListener {
            Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show()
        }

        setupVaoBottomNav(R.id.nav_vao_workers)
    }
}
