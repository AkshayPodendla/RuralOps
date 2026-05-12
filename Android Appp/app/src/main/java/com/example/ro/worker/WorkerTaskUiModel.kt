package com.example.ro.worker

data class WorkerTaskUiModel(
    val complaintId: String,
    val title: String,
    val location: String,
    val status: String,
    val createdAt: String,
    val priority: String,
    val imageUrl: String? = null,
)
