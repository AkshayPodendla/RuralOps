package com.example.ro

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

class ImpactAdapter : RecyclerView.Adapter<ImpactAdapter.ViewHolder>() {

    private val items = listOf(
        "Impact 1",
        "Impact 2"
    )

    inner class ViewHolder(val view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_impact_card, parent, false)

        // ViewPager2 requires its pages to fill the parent container.
        // Using MATCH_PARENT for both dimensions to avoid the IllegalStateException.
        val params = RecyclerView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        view.layoutParams = params

        return ViewHolder(view)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        // optional binding
    }
}