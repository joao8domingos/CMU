package com.example.backend.repository

import com.example.backend.model.Report
import com.example.backend.model.ReportReason
import com.example.backend.model.ReportStatus
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDateTime

interface ReportRepository : JpaRepository<Report, String> {

    // Verifica duplicado: já reportou este alvo com esta razão
    fun existsByReporterIdAndTargetIdAndReason(
        reporterId: String, targetId: String, reason: ReportReason
    ): Boolean

    // Para ver os detalhes dos reports de um alvo específico
    fun findByTargetIdAndReasonAndStatus(
        targetId: String, reason: ReportReason, status: ReportStatus
    ): List<Report>

    // Conta PROCESSED do alvo por reason (para calcular tier)
    fun countByTargetIdAndReasonAndStatus(
        targetId: String, reason: ReportReason, status: ReportStatus
    ): Int

    // Verifica retaliação: o alvo reportou o reporter recentemente?
    fun existsByReporterIdAndTargetIdAndCreatedAtAfter(
        reporterId: String, targetId: String, createdAt: LocalDateTime
    ): Boolean

    // Para ver o histórico de reports feitos por um user específico
    fun findByReporterIdAndTargetId(reporterId: String, targetId: String): List<Report>

    // Conta todos os PENDING do alvo (para o aviso discreto no próprio perfil)
    fun countByTargetIdAndStatus(targetId: String, status: ReportStatus): Int
}