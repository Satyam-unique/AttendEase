package com.attendease.data.repository

import com.attendease.data.api.ApiService
import com.attendease.data.models.DashboardData
import com.attendease.data.models.SubjectDetailData
import com.attendease.utils.NetworkUtils

class DashboardRepository(private val apiService: ApiService) {

    suspend fun getDashboard(semesterId: String? = null, date: String? = null): Resource<DashboardData> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.getDashboard(semesterId, date) },
            transform = { it.data ?: throw IllegalStateException("Missing dashboard payload") }
        )
    }

    suspend fun getSubjectDashboard(subjectId: String): Resource<SubjectDetailData> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.getSubjectDashboard(subjectId) },
            transform = { it.data ?: throw IllegalStateException("Missing subject detail") }
        )
    }
}
