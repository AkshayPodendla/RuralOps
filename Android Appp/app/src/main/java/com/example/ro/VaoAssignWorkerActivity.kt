package com.example.ro

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.api.ApiClient
import com.example.ro.api.ApiErrorParser
import com.example.ro.vao.VaoWorkerAssignAdapter
import com.example.ro.vao.VaoWorkerUiModel
import com.example.ro.vao.VaoComplaintsListFragment
import kotlinx.coroutines.launch

class VaoAssignWorkerActivity : AppCompatActivity() {

    private var complaintId: String? = null
    private var allWorkers: List<VaoWorkerUiModel> = emptyList()
    private var adapter: VaoWorkerAssignAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_assign_worker_by_vao)

        complaintId = intent.getStringExtra(VaoComplaintsListFragment.EXTRA_COMPLAINT_ID)

        findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rvAssignWorker)
        rv.layoutManager = LinearLayoutManager(this)

        adapter = VaoWorkerAssignAdapter(
            onAssign = { worker ->
                assign(worker)
            }
        )
        rv.adapter = adapter

        val etSearch = findViewById<EditText>(R.id.etSearchActive)
        etSearch?.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: android.text.Editable?) {
                applyFilter(s?.toString() ?: "")
            }
        })

        loadWorkers()
    }

    private fun loadWorkers() {
        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            toast("Please login as VAO")
            return
        }

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.getVaoWorkersForVillage("Bearer $token")
                if (res.isSuccessful && res.body() != null) {
                    val activeWorkers = res.body()!!
                        .filter { it.status == "ACTIVE" }
                        .map {
                            VaoWorkerUiModel(
                                name = it.name,
                                currentTaskId = it.workerId,
                                inQueue = 0,
                                status = VaoWorkerUiModel.Status.ACTIVE
                            )
                        }

                    allWorkers = activeWorkers
                    adapter?.submit(activeWorkers)
                } else {
                    toast(ApiErrorParser.message(res))
                }
            } catch (e: Exception) {
                toast(e.message ?: "Network error")
            }
        }
    }

    private fun applyFilter(query: String) {
        val q = query.trim().lowercase()
        if (q.isBlank()) {
            adapter?.submit(allWorkers)
            return
        }

        adapter?.submit(
            allWorkers.filter {
                it.name.lowercase().contains(q) || it.currentTaskId.lowercase().contains(q)
            }
        )
    }

    private fun assign(worker: VaoWorkerUiModel) {
        val id = complaintId
        if (id.isNullOrBlank()) {
            toast("Missing complaint")
            return
        }

        val token = SessionManager(this).getAccessToken()
        if (token.isNullOrBlank()) {
            toast("Please login as VAO")
            return
        }

        lifecycleScope.launch {
            try {
                val res = ApiClient.api.assignVaoComplaintWorker(
                    authorization = "Bearer $token",
                    complaintId = id,
                    request = com.example.ro.api.RuralOpsApi.VaoAssignWorkerRequest(
                        workerId = worker.currentTaskId
                    )
                )

                if (res.isSuccessful) {
                    toast("Assigned")
                    finish()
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
