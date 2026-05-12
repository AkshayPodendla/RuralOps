package com.example.ro.vao

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.R

class VaoWorkerAdapter : RecyclerView.Adapter<VaoWorkerAdapter.VH>() {

    private val items: MutableList<VaoWorkerUiModel> = mutableListOf()

    fun submit(list: List<VaoWorkerUiModel>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_worker_card, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtWorkerName: TextView = itemView.findViewById(R.id.txtWorkerName)
        private val txtCurrentID: TextView = itemView.findViewById(R.id.txtCurrentID)
        private val txtInQueue: TextView = itemView.findViewById(R.id.txtInQueue)
        private val txtWorkerStatus: TextView = itemView.findViewById(R.id.txtWorkerStatus)

        fun bind(item: VaoWorkerUiModel) {
            txtWorkerName.text = item.name
            txtCurrentID.text = "Current: ${item.currentTaskId}"
            txtInQueue.text = "In Queue: ${item.inQueue}"
            txtWorkerStatus.text = when (item.status) {
                VaoWorkerUiModel.Status.ACTIVE -> "Active"
                VaoWorkerUiModel.Status.ON_LEAVE -> "On Leave"
            }
        }
    }
}
