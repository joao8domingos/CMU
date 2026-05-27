package com.example.backend.model

import jakarta.persistence.*
import java.time.LocalDateTime

enum class ReportReason {
    FAKE_ROUTE, NO_SHOW, INAPPROPRIATE_BEHAVIOR, FAKE_ACCOUNT, PAYMENT_ISSUE
}

enum class ReportStatus {
    PENDING, PROCESSED, IGNORED
}

@Entity
@Table(
    name = "reports",
    uniqueConstraints = [UniqueConstraint(columnNames = ["reporter_id", "target_id", "reason"])]
)
data class Report(
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    val id: String? = null,

    @Column(name = "reporter_id", nullable = false)
    val reporterId: String,

    @Column(name = "target_id", nullable = false)
    val targetId: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val reason: ReportReason,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: ReportStatus = ReportStatus.PENDING,

    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)