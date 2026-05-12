package com.example.ro

data class Complaint(
    val id: String,
    val title: String,
    val location: String,
    val date: String,
    val time: String,
    val status: String,
    val priority: String,
    val imageUrls: List<String>
)