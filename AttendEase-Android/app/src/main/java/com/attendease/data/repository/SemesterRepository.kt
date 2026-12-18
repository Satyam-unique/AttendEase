package com.attendease.data.repository

import com.attendease.data.api.ApiService
import com.attendease.data.models.CreateSemesterRequest
import com.attendease.data.models.SemesterDto
import com.attendease.data.models.UpdateSemesterRequest
import com.attendease.utils.NetworkUtils

class SemesterRepository(private val apiService: ApiService) {

    suspend fun getSemesters(): Resource<List<SemesterDto>> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.getSemesters() },
            transform = { it.data?.semesters ?: emptyList() }
        )
    }

    suspend fun createSemester(
        semesterNumber: Int,
        academicYear: String,
        isActive: Boolean? = null
    ): Resource<SemesterDto> {
        return NetworkUtils.safeApiCall(
            apiCall = {
                apiService.createSemester(
                    CreateSemesterRequest(semesterNumber, academicYear, isActive)
                )
            },
            transform = { it.data?.semester ?: throw IllegalStateException("Missing semester") }
        )
    }

    suspend fun updateSemester(
        id: String,
        semesterNumber: Int?,
        academicYear: String?,
        isActive: Boolean? = null
    ): Resource<SemesterDto> {
        return NetworkUtils.safeApiCall(
            apiCall = {
                apiService.updateSemester(
                    id,
                    UpdateSemesterRequest(semesterNumber, academicYear, isActive)
                )
            },
            transform = { it.data?.semester ?: throw IllegalStateException("Missing semester") }
        )
    }

    suspend fun activateSemester(id: String): Resource<SemesterDto> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.activateSemester(id) },
            transform = { it.data?.semester ?: throw IllegalStateException("Missing semester") }
        )
    }

    suspend fun deleteSemester(id: String): Resource<Unit> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.deleteSemester(id) },
            transform = { Unit }
        )
    }
}
