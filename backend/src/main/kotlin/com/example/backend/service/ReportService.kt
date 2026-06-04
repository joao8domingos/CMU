package com.example.backend.service

import com.example.backend.dto.CreateReportRequest
import com.example.backend.dto.ReportStatusResponse
import com.example.backend.model.Report
import com.example.backend.model.ReportReason
import com.example.backend.model.ReportStatus
import com.example.backend.repository.RatingRepository
import com.example.backend.repository.ReportRepository
import com.example.backend.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.text.SimpleDateFormat
import java.util.*
import com.example.backend.repository.ReservationRepository
import com.example.backend.repository.RideRepository

@Service
class ReportService(
    private val reportRepository: ReportRepository,
    private val userRepository: UserRepository,
    private val ratingRepository: RatingRepository,
    private val rideRepository: RideRepository,
    private val reservationRepository: ReservationRepository
) {

    private val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm")

    // Verifica se os dois utilizadores partilharam uma viagem que já ocorreu
    private fun haveSharedPastRide(userAId: String, userBId: String): Boolean {
        val now = Date()
    
        // viagens PASSADAS onde userA foi condutor
        val pastRidesAsDriverA = rideRepository.findByDriverUserId(userAId)
            .filter { ride ->
                try { sdf.parse(ride.departureTime)?.before(now) == true }
                catch (_: Exception) { false }
            }
            .map { it.id ?: "" }
            .toSet()
    
        // userB foi passageiro ACTIVO numa viagem passada de userA
        val bWasPassengerOfA = reservationRepository
            .findByPassengerIdAndStatus(userBId, "ACTIVE")  // ← só reservas activas
            .any { it.rideId in pastRidesAsDriverA }
    
        if (bWasPassengerOfA) return true
    
        // viagens PASSADAS onde userB foi condutor
        val pastRidesAsDriverB = rideRepository.findByDriverUserId(userBId)
            .filter { ride ->
                try { sdf.parse(ride.departureTime)?.before(now) == true }
                catch (_: Exception) { false }
            }
            .map { it.id ?: "" }
            .toSet()
    
        // userA foi passageiro ACTIVO numa viagem passada de userB
        val aWasPassengerOfB = reservationRepository
            .findByPassengerIdAndStatus(userAId, "ACTIVE")  // ← só reservas activas
            .any { it.rideId in pastRidesAsDriverB }
    
        return aWasPassengerOfB
    }

    @Transactional
    fun createReport(request: CreateReportRequest) {
        val reporterId = request.reporterId
        val targetId   = request.targetId

        // Não pode reportar-se a si próprio
        if (reporterId == targetId) return

        // Verifica se partilharam uma viagem passada
        if (!haveSharedPastRide(reporterId, targetId)) return

        val reason = ReportReason.valueOf(request.reason)

        // Duplicado: já reportou este alvo com esta razão → ignorar silenciosamente
        if (reportRepository.existsByReporterIdAndTargetIdAndReason(reporterId, targetId, reason)) return

        // Retaliação: o alvo reportou o reporter na última semana?
        val oneWeekAgo = LocalDateTime.now().minusWeeks(1)
        val isRetaliation = reportRepository.existsByReporterIdAndTargetIdAndCreatedAtAfter(
            targetId, reporterId, oneWeekAgo
        )

        val status = if (isRetaliation) ReportStatus.IGNORED else ReportStatus.PENDING

        reportRepository.save(
            Report(reporterId = reporterId, targetId = targetId, reason = reason, status = status)
        )

        if (status == ReportStatus.PENDING) {
            checkAndApplyPenalties(targetId, reason)
        }
    }

    /**
     * Processa o alvo em lotes de peso-3. Cada lote dispara uma penalização escalonada.
     * Utilizadores com trustScore < 0.5 têm peso 0.5 (precisam de 6 reports para 1 lote).
     */
    private fun checkAndApplyPenalties(targetId: String, reason: ReportReason) {
        var pendingReports = reportRepository
            .findByTargetIdAndReasonAndStatus(targetId, reason, ReportStatus.PENDING)
            .sortedBy { it.createdAt }

        while (true) {
            // Mapeia cada report para (report, peso)
            val weighted = pendingReports.map { report ->
                val reporter = userRepository.findById(report.reporterId).orElse(null)
                val weight   = if (reporter != null && reporter.trustScore < 0.5) 0.5 else 1.0
                Pair(report, weight)
            }

            val totalWeight = weighted.sumOf { it.second }
            if (totalWeight < 3.0) break

            // Apanha o mínimo de reports que somam peso >= 3
            var remaining = 3.0
            val batch = mutableListOf<Report>()
            for ((report, weight) in weighted) {
                if (remaining <= 0.0) break
                batch.add(report)
                remaining -= weight
            }

            // Tier baseado nos reports já PROCESSED (antes de guardar este lote)
            val processedCount = reportRepository.countByTargetIdAndReasonAndStatus(
                targetId, reason, ReportStatus.PROCESSED
            )
            val tier    = (processedCount / 3) + 1
            val penalty = minOf(0.20 + (tier - 1) * 0.05, 0.35)

            // Aplica penalização ao alvo
            val target = userRepository.findById(targetId).orElse(null) ?: break
            val wasAlreadyShadowbanned = target.isShadowbanned
            val newTrustScore = maxOf(0.0, target.trustScore - penalty)

            userRepository.save(
                target.copy(
                    trustScore    = newTrustScore,
                    isShadowbanned = newTrustScore < 0.3,
                    isBlocked      = newTrustScore < 0.1
                )
            )

            // Se acabou de entrar em shadowban, invalida avaliações anteriores retroativamente
            if (!wasAlreadyShadowbanned && newTrustScore < 0.3) {

                val updatedRatings = ratingRepository
                    .findByAuthorUserId(targetId)
                    .map { it.copy(countedInAverage = false) }
                ratingRepository.saveAll(updatedRatings)
            }

            // Marca o lote como PROCESSED
            batch.forEach { it.status = ReportStatus.PROCESSED }
            reportRepository.saveAll(batch)

            // Atualiza a lista local para a próxima iteração
            pendingReports = pendingReports.filter { it.status == ReportStatus.PENDING }
        }
    }

    fun getReportStatus(requesterId: String, targetId: String): ReportStatusResponse {
        val existing = reportRepository.findByReporterIdAndTargetId(requesterId, targetId)
        val reportedReasons = existing.map { it.reason.name }
    
        val hasPendingWarning = if (requesterId == targetId) {
            reportRepository.countByTargetIdAndStatus(targetId, ReportStatus.PENDING) > 0
        } else false
    
        // Não pode reportar a si próprio
        val canReport = if (requesterId == targetId) false
                        else haveSharedPastRide(requesterId, targetId)
    
        return ReportStatusResponse(reportedReasons, hasPendingWarning, canReport)
    }
}