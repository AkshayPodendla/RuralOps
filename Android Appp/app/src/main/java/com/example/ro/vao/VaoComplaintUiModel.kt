package com.example.ro.vao

data class VaoComplaintUiModel(
    val id: String,
    val priority: String,
    val title: String,
    val location: String,
    val reportedBy: String,
    val timeAgo: String,
    val assignedWorker: String? = null,
    val statusQueue: String? = null,
    val imageUrls: List<String> = emptyList(),
)
