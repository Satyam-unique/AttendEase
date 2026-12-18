package com.attendease.data.repository

import com.attendease.data.api.ApiService
import com.attendease.data.models.CreateSubjectRequest
import com.attendease.data.models.SubjectDto
import com.attendease.data.models.UpdateSubjectRequest
import com.attendease.utils.NetworkUtils

class SubjectRepository(private val apiService: ApiService) {

    suspend fun getSubjects(semesterId: String? = null): Resource<List<SubjectDto>> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.getSubjects(semesterId) },
            transform = { it.data?.subjects ?: emptyList() }
        )
    }

    suspend fun createSubject(
        semesterId: String?,
        subjectName: String,
        subjectCode: String,
        subjectType: String
    ): Resource<SubjectDto> {
        return NetworkUtils.safeApiCall(
            apiCall = {
                apiService.createSubject(
                    CreateSubjectRequest(semesterId, subjectName, subjectCode, subjectType)
                )
            },
            transform = { it.data?.subject ?: throw IllegalStateException("Missing subject") }
        )
    }

    suspend fun updateSubject(
        id: String,
        subjectName: String,
        subjectCode: String,
        subjectType: String
    ): Resource<SubjectDto> {
        return NetworkUtils.safeApiCall(
            apiCall = {
                apiService.updateSubject(
                    id,
                    UpdateSubjectRequest(subjectName, subjectCode, subjectType)
                )
            },
            transform = { it.data?.subject ?: throw IllegalStateException("Missing subject") }
        )
    }

    suspend fun deleteSubject(id: String): Resource<Unit> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.deleteSubject(id) },
            transform = { Unit }
        )
    }
}
