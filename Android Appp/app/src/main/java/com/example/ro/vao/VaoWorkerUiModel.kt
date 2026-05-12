package com.example.ro.vao

data class VaoWorkerUiModel(
    val name: String,
    val currentTaskId: String,
    val inQueue: Int,
    val status: Status,
) {
    enum class Status {
        ACTIVE,
        ON_LEAVE,
    }
}
