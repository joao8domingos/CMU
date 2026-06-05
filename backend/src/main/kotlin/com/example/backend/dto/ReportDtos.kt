package com.example.backend.dto

data class CreateReportRequest(
    val reporterId: String,
    val targetId: String,
    val reason: String
)

data class ReportStatusResponse(
    val reportedReasons: List<String>,  // razões que o requester já reportou sobre o alvo
    val hasPendingWarning: Boolean,      // só true quando requesterId == targetId e tem reports pending
    val canReport: Boolean = false
)