package com.example.project.data.remote

import com.example.project.data.model.CreateReportRequest
import com.example.project.data.model.ReportStatusResponse
import retrofit2.http.*

interface ReportApi {

    @POST("api/reports")
    suspend fun createReport(@Body request: CreateReportRequest)

    @GET("api/reports/status")
    suspend fun getReportStatus(
        @Query("requesterId") requesterId: String,
        @Query("targetId") targetId: String
    ): ReportStatusResponse
}