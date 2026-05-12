package com.example.ro.vao

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.ro.R

class VaoComplaintAdapter(
    private val onPrimaryAction: (VaoComplaintUiModel) -> Unit,
) : RecyclerView.Adapter<VaoComplaintAdapter.VH>() {

    private val items: MutableList<VaoComplaintUiModel> = mutableListOf()

    fun submit(list: List<VaoComplaintUiModel>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vao_complaints, parent, false)
        return VH(view, onPrimaryAction)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class VH(
        itemView: View,
        private val onPrimaryAction: (VaoComplaintUiModel) -> Unit,
    ) : RecyclerView.ViewHolder(itemView) {

        private val txtPriority: TextView = itemView.findViewById(R.id.txtPriority)
        private val txtComplaintId: TextView = itemView.findViewById(R.id.txtComplaintId)
        private val txtTitle: TextView = itemView.findViewById(R.id.txtTitle)
        private val txtLocation: TextView = itemView.findViewById(R.id.txtLocation)
        private val txtReportedByCard: TextView = itemView.findViewById(R.id.txtReportedByCard)
        private val txtTime: TextView = itemView.findViewById(R.id.txtTime)
        private val btnAction: Button = itemView.findViewById(R.id.btnAction)
        private val imgComplaint: ImageView = itemView.findViewById(R.id.imgComplaint)
        private val layoutFooter: LinearLayout = itemView.findViewById(R.id.layoutFooter)
        private val txtAssignedWorker: TextView = itemView.findViewById(R.id.txtAssignedWorker)
        private val txtStatusQueue: TextView = itemView.findViewById(R.id.txtStatusQueue)

        fun bind(item: VaoComplaintUiModel) {
            txtPriority.text = item.priority
            txtComplaintId.text = item.id
            txtTitle.text = item.title
            txtLocation.text = item.location
            txtReportedByCard.text = "Reported by: ${item.reportedBy}"
            txtTime.text = item.timeAgo

            val firstUrl = item.imageUrls.firstOrNull()
            if (!firstUrl.isNullOrBlank()) {
                imgComplaint.load(firstUrl) {
                    placeholder(R.drawable.ic_launcher_foreground)
                    error(R.drawable.ic_launcher_foreground)
                    crossfade(true)
                }
            } else {
                imgComplaint.setImageResource(R.drawable.ic_launcher_foreground)
            }

            val hasFooter = !item.assignedWorker.isNullOrBlank() || !item.statusQueue.isNullOrBlank()
            layoutFooter.visibility = if (hasFooter) View.VISIBLE else View.GONE

            txtAssignedWorker.text = "Assigned to: ${item.assignedWorker ?: "-"}"
            txtStatusQueue.text = "Status: ${item.statusQueue ?: "-"}"

            btnAction.setOnClickListener { onPrimaryAction(item) }
        }
    }
}
