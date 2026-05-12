package com.example.ro.vao

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.R

class VaoWorkerAssignAdapter(
    private val onAssign: (VaoWorkerUiModel) -> Unit,
) : RecyclerView.Adapter<VaoWorkerAssignAdapter.VH>() {

    private val items: MutableList<VaoWorkerUiModel> = mutableListOf()

    fun submit(list: List<VaoWorkerUiModel>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_worker_assign_card, parent, false)
        return VH(view, onAssign)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class VH(
        itemView: View,
        private val onAssign: (VaoWorkerUiModel) -> Unit,
    ) : RecyclerView.ViewHolder(itemView) {
        private val txtWorkerNameAssign: TextView = itemView.findViewById(R.id.txtWorkerNameAssign)
        private val txtCurrentTaskAssign: TextView = itemView.findViewById(R.id.txtCurrentTaskAssign)
        private val txtInQueueAssign: TextView = itemView.findViewById(R.id.txtInQueueAssign)
        private val btnAssignNow: Button = itemView.findViewById(R.id.btnAssignNow)

        fun bind(item: VaoWorkerUiModel) {
            txtWorkerNameAssign.text = item.name
            txtCurrentTaskAssign.text = "Current: ${item.currentTaskId}"
            txtInQueueAssign.text = "In Queue: ${item.inQueue}"
            btnAssignNow.setOnClickListener { onAssign(item) }
        }
    }
}
