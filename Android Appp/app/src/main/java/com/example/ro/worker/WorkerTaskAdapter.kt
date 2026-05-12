package com.example.ro.worker

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.ro.R

class WorkerTaskAdapter(
    private val onItemClick: (WorkerTaskUiModel) -> Unit,
) : RecyclerView.Adapter<WorkerTaskAdapter.VH>() {

    private val items: MutableList<WorkerTaskUiModel> = mutableListOf()

    fun submit(list: List<WorkerTaskUiModel>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_complaint, parent, false)
        return VH(view, onItemClick)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class VH(
        itemView: View,
        private val onItemClick: (WorkerTaskUiModel) -> Unit,
    ) : RecyclerView.ViewHolder(itemView) {

        private val tvPriority: TextView = itemView.findViewById(R.id.tvPriority)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvLocation: TextView = itemView.findViewById(R.id.tvLocation)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvComplaintId: TextView = itemView.findViewById(R.id.tvComplaintId)
        private val ivImage: ImageView = itemView.findViewById(R.id.ivImage)

        fun bind(item: WorkerTaskUiModel) {
            tvPriority.text = item.priority
            tvTitle.text = item.title
            tvLocation.text = item.location
            tvDate.text = item.createdAt
            tvStatus.text = item.status.replace('_', ' ')
            tvComplaintId.text = item.complaintId

            if (!item.imageUrl.isNullOrBlank()) {
                ivImage.load(item.imageUrl) {
                    placeholder(R.drawable.ic_launcher_foreground)
                    error(R.drawable.ic_launcher_foreground)
                    crossfade(true)
                }
            } else {
                ivImage.setImageResource(R.drawable.ic_launcher_foreground)
            }

            itemView.setOnClickListener { onItemClick(item) }
        }
    }
}
