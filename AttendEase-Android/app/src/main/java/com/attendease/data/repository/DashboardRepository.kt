package com.attendease.data.repository

import com.attendease.data.api.ApiService
import com.attendease.data.models.DashboardData
import com.attendease.data.models.SubjectDetailData
import com.attendease.utils.DateUtils
import com.attendease.utils.NetworkUtils
import com.attendease.utils.SessionManager

class DashboardRepository(
    private val apiService: ApiService,
    private val sessionManager: SessionManager? = null
) {

    suspend fun getDashboard(semesterId: String? = null, date: String? = null): Resource<DashboardData> {
        val result = NetworkUtils.safeApiCall(
            apiCall = { apiService.getDashboard(semesterId, date) },
            transform = { it.data ?: throw IllegalStateException("Missing dashboard payload") }
        )
        if (result is Resource.Success && semesterId == null) {
            sessionManager?.saveDashboardCache(result.data)
        }
        return result
    }

    fun getCachedDashboard(todayIso: String = DateUtils.todayIso()): DashboardData? {
        return sessionManager?.getCachedDashboard(todayIso)
    }

    suspend fun getSubjectDashboard(subjectId: String): Resource<SubjectDetailData> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.getSubjectDashboard(subjectId) },
            transform = { it.data ?: throw IllegalStateException("Missing subject detail") }
        )
    }
}
