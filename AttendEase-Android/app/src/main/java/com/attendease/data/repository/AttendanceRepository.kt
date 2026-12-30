package com.attendease.data.repository

import com.attendease.data.api.ApiService
import com.attendease.data.models.AttendanceRecordDto
import com.attendease.data.models.ClassEntryRequest
import com.attendease.data.models.MarkAttendanceRequest
import com.attendease.data.models.UpdateAttendanceRequest
import com.attendease.utils.NetworkUtils

class AttendanceRepository(private val apiService: ApiService) {

    suspend fun getAttendance(
        semesterId: String? = null,
        subjectId: String? = null,
        date: String? = null,
        month: String? = null,
        status: String? = null,
        all: String? = null
    ): Resource<List<AttendanceRecordDto>> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.getAttendance(semesterId, subjectId, date, month, status, all) },
            transform = { it.data?.records ?: emptyList() }
        )
    }

    suspend fun markAttendance(
        subjectId: String,
        date: String,
        classes: List<ClassEntryRequest>
    ): Resource<List<AttendanceRecordDto>> {
        return NetworkUtils.safeApiCall(
            apiCall = {
                apiService.markAttendance(
                    MarkAttendanceRequest(subjectId = subjectId, date = date, classes = classes)
                )
            },
            transform = { it.data?.records ?: emptyList() }
        )
    }

    suspend fun markScheduledSlot(
        scheduleSlotId: String,
        date: String,
        status: String
    ): Resource<AttendanceRecordDto> {
        return NetworkUtils.safeApiCall(
            apiCall = {
                apiService.markAttendance(
                    MarkAttendanceRequest(
                        scheduleSlotId = scheduleSlotId,
                        date = date,
                        status = status
                    )
                )
            },
            transform = {
                it.data?.records?.firstOrNull()
                    ?: throw IllegalStateException("Missing marked attendance record")
            }
        )
    }

    suspend fun updateAttendance(
        id: String,
        status: String
    ): Resource<AttendanceRecordDto> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.updateAttendance(id, UpdateAttendanceRequest(status = status)) },
            transform = { it.data?.record ?: throw IllegalStateException("Missing record") }
        )
    }

    suspend fun deleteAttendance(id: String): Resource<Unit> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.deleteAttendance(id) },
            transform = { Unit }
        )
    }
}
