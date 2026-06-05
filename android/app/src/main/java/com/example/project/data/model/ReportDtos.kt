package com.example.project.data.model

data class CreateReportRequest(
    val reporterId: String,
    val targetId: String,
    val reason: String
)

data class ReportStatusResponse(
    val reportedReasons: List<String>,
    val hasPendingWarning: Boolean,
    val canReport: Boolean = false
)

enum class ReportReason(val displayName: String) {
    FAKE_ROUTE("Rota falsa"),
    NO_SHOW("Não apareceu"),
    INAPPROPRIATE_BEHAVIOR("Comportamento inadequado"),
    FAKE_ACCOUNT("Conta falsa"),
    PAYMENT_ISSUE("Problema de pagamento")
}