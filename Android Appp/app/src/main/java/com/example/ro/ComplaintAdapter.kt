package com.example.ro

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load

class ComplaintAdapter(
    private val complaints: List<Complaint>,
    private val onItemClick: (Complaint) -> Unit,
    private val onImageClick: (Complaint) -> Unit
) : RecyclerView.Adapter<ComplaintAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvId: TextView = view.findViewById(R.id.tvComplaintId)
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvLocation: TextView = view.findViewById(R.id.tvLocation)
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvPriority: TextView = view.findViewById(R.id.tvPriority)
        val ivImage: ImageView = view.findViewById(R.id.ivImage)
        val tvMoreCount: TextView = view.findViewById(R.id.tvMoreCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_complaint, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = complaints[position]

        holder.tvId.text = item.id
        holder.tvTitle.text = item.title
        holder.tvLocation.text = item.location
        holder.tvDate.text = "${item.date} • ${item.time}"
        holder.tvStatus.text = item.status
        holder.tvPriority.text = "${item.priority} Priority"

        val firstUrl = item.imageUrls.firstOrNull()
        if (!firstUrl.isNullOrBlank()) {
            holder.ivImage.load(firstUrl) {
                placeholder(R.drawable.ic_trash)
                error(R.drawable.ic_trash)
                crossfade(true)
            }
        } else {
            holder.ivImage.setImageResource(R.drawable.ic_trash)
        }

        val extraCount = (item.imageUrls.size - 1).coerceAtLeast(0)
        if (extraCount > 0) {
            holder.tvMoreCount.visibility = View.VISIBLE
            holder.tvMoreCount.text = "+$extraCount"
        } else {
            holder.tvMoreCount.visibility = View.GONE
        }

        // Status Styling
        if (item.status == "Resolved") {
            holder.tvStatus.setTextColor(Color.parseColor("#2E7D32"))
        } else {
            holder.tvStatus.setTextColor(Color.parseColor("#1976D2"))
        }

        // Added: Handle the click on the entire card
        holder.itemView.setOnClickListener {
            onItemClick(item)
        }

        holder.ivImage.setOnClickListener {
            if (item.imageUrls.isNotEmpty()) {
                onImageClick(item)
            }
        }

        holder.tvMoreCount.setOnClickListener {
            if (item.imageUrls.isNotEmpty()) {
                onImageClick(item)
            }
        }
    }

    override fun getItemCount() = complaints.size
}