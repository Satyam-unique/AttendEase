package com.attendease.data.repository

import com.attendease.data.api.ApiService
import com.attendease.data.models.CreateScheduleSlotRequest
import com.attendease.data.models.ImportScheduleRequest
import com.attendease.data.models.ImportScheduleSlotRequest
import com.attendease.data.models.ScheduleImportData
import com.attendease.data.models.ScheduleSlotDto
import com.attendease.data.models.TodayScheduleDto
import com.attendease.data.models.UpdateScheduleSlotRequest
import com.attendease.utils.NetworkUtils

class ScheduleRepository(private val apiService: ApiService) {

    suspend fun getWeeklySchedule(
        semesterId: String? = null,
        dayOfWeek: Int? = null
    ): Resource<List<ScheduleSlotDto>> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.getSchedule(semesterId, dayOfWeek) },
            transform = { it.data?.slots ?: emptyList() }
        )
    }

    suspend fun getTodaySchedule(date: String? = null): Resource<TodayScheduleDto> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.getTodaySchedule(date) },
            transform = { it.data ?: throw IllegalStateException("Missing schedule payload") }
        )
    }

    suspend fun createSlot(request: CreateScheduleSlotRequest): Resource<ScheduleSlotDto> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.createScheduleSlot(request) },
            transform = { it.data?.slot ?: throw IllegalStateException("Missing slot") }
        )
    }

    suspend fun updateSlot(id: String, request: UpdateScheduleSlotRequest): Resource<ScheduleSlotDto> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.updateScheduleSlot(id, request) },
            transform = { it.data?.slot ?: throw IllegalStateException("Missing slot") }
        )
    }

    suspend fun deleteSlot(id: String): Resource<Unit> {
        return NetworkUtils.safeApiCall(
            apiCall = { apiService.deleteScheduleSlot(id) },
            transform = { Unit }
        )
    }

    suspend fun importSchedule(
        slots: List<ImportScheduleSlotRequest>,
        semesterId: String? = null,
        replaceExisting: Boolean = true
    ): Resource<ScheduleImportData> {
        return NetworkUtils.safeApiCall(
            apiCall = {
                apiService.importSchedule(
                    ImportScheduleRequest(
                        semesterId = semesterId,
                        replaceExisting = replaceExisting,
                        slots = slots
                    )
                )
            },
            transform = { it.data ?: throw IllegalStateException("Missing import result") }
        )
    }
}
