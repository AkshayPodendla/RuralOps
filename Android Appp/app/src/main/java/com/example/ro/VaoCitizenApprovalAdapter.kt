package com.example.ro

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ro.api.VaoCitizenSummaryResponse

class VaoCitizenApprovalAdapter(
    private val onApprove: (VaoCitizenSummaryResponse) -> Unit,
    private val onReject: (VaoCitizenSummaryResponse) -> Unit,
    private val onImageClick: (String) -> Unit
) : RecyclerView.Adapter<VaoCitizenApprovalAdapter.VH>() {

    private var items: List<VaoCitizenSummaryResponse> = emptyList()
    private var showDecisionButtons: Boolean = true

    fun submit(newItems: List<VaoCitizenSummaryResponse>) {
        items = newItems
        notifyDataSetChanged()
    }

    fun setShowDecisionButtons(show: Boolean) {
        showDecisionButtons = show
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vao_citizen_approval, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.bind(item, showDecisionButtons, onApprove, onReject, onImageClick)
    }

    override fun getItemCount(): Int = items.size

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val tvName: TextView = itemView.findViewById(R.id.tvName)
        private val tvAadhaar: TextView = itemView.findViewById(R.id.tvAadhaar)
        private val tvPhone: TextView = itemView.findViewById(R.id.tvPhone)
        private val tvAddress: TextView = itemView.findViewById(R.id.tvAddress)
        private val btnApprove: TextView = itemView.findViewById(R.id.btnApprove)
        private val btnReject: TextView = itemView.findViewById(R.id.btnReject)

        fun bind(
            item: VaoCitizenSummaryResponse,
            showDecisionButtons: Boolean,
            onApprove: (VaoCitizenSummaryResponse) -> Unit,
            onReject: (VaoCitizenSummaryResponse) -> Unit,
            onImageClick: (String) -> Unit
        ) {
            tvName.text = item.fullName
            tvAadhaar.text = item.aadhaarMasked ?: "Aadhaar: •••• •••• ••••"
            tvPhone.text = item.phoneNumber
            tvAddress.text = item.addressText ?: "${item.villageName}, ${item.mandalName}"

            val photo = item.profilePhotoUrl
            itemView.findViewById<ImageView>(R.id.ivUserIcon)?.setOnClickListener {
                if (!photo.isNullOrBlank()) {
                    onImageClick(photo)
                }
            }

            // Status logic removed as requested

            btnApprove.visibility = if (showDecisionButtons) View.VISIBLE else View.GONE
            btnReject.visibility = if (showDecisionButtons) View.VISIBLE else View.GONE

            btnApprove.setOnClickListener { onApprove(item) }
            btnReject.setOnClickListener { onReject(item) }
        }
    }
}
