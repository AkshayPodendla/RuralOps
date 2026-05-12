package com.example.ro.vao

import com.example.ro.api.ComplaintResponse

internal object VaoApiMapper {

    fun toUiModel(c: ComplaintResponse): VaoComplaintUiModel {
        val priorityText = c.priority?.let { priorityLabel(it) } ?: "-"

        val location = when {
            !c.areaName.isNullOrBlank() && !c.villageName.isNullOrBlank() -> "${c.areaName} • ${c.villageName}"
            !c.areaName.isNullOrBlank() -> c.areaName
            !c.villageName.isNullOrBlank() -> c.villageName
            else -> "-"
        }

        val reportedBy = c.citizenId ?: "Citizen"

        val imageUrls = when {
            !c.beforeImageUrls.isNullOrEmpty() -> c.beforeImageUrls.filter { !it.isNullOrBlank() }
            !c.beforeImageUrl.isNullOrBlank() -> listOf(c.beforeImageUrl)
            else -> emptyList()
        }

        return VaoComplaintUiModel(
            id = c.complaintId,
            priority = priorityText,
            title = c.category ?: "Complaint",
            location = location,
            reportedBy = reportedBy,
            timeAgo = c.createdAt ?: "",
            assignedWorker = c.workerName,
            statusQueue = c.status,
            imageUrls = imageUrls,
        )
    }

    private fun priorityLabel(p: Int): String {
        return when (p) {
            5 -> "Highest"
            4 -> "High"
            3 -> "Medium"
            2 -> "Low"
            1 -> "Lowest"
            else -> p.toString()
        }
    }
}
