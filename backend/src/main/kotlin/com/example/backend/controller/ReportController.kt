package com.example.backend.controller

import com.example.backend.dto.CreateReportRequest
import com.example.backend.dto.ReportStatusResponse
import com.example.backend.service.ReportService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = ["*"])
class ReportController(private val reportService: ReportService) {

    @PostMapping
    fun createReport(@RequestBody request: CreateReportRequest): ResponseEntity<Void> {
        reportService.createReport(request)
        return ResponseEntity.ok().build()
    }

    @GetMapping("/status")
    fun getReportStatus(
        @RequestParam requesterId: String,
        @RequestParam targetId: String
    ): ResponseEntity<ReportStatusResponse> =
        ResponseEntity.ok(reportService.getReportStatus(requesterId, targetId))
}