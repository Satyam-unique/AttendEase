package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.AttendanceRecordDto
import com.attendease.data.models.DashboardData
import com.attendease.data.repository.AttendanceRepository
import com.attendease.data.repository.DashboardRepository
import com.attendease.data.repository.Resource
import com.attendease.utils.DateUtils
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

enum class ExportFormat {
    EXCEL,
    PDF
}

data class ExportPayload(
    val format: ExportFormat,
    val dashboard: DashboardData,
    val records: List<AttendanceRecordDto>
)

class ExportViewModel(
    private val dashboardRepository: DashboardRepository,
    private val attendanceRepository: AttendanceRepository
) : ViewModel() {

    private val _exportState = MutableLiveData<Resource<ExportPayload>?>()
    val exportState: LiveData<Resource<ExportPayload>?> = _exportState

    fun prepareExport(format: ExportFormat) {
        _exportState.value = Resource.Loading
        viewModelScope.launch {
            val dashboardDeferred = async {
                dashboardRepository.getDashboard(date = DateUtils.todayIso())
            }
            val recordsDeferred = async {
                attendanceRepository.getAttendance(all = "true")
            }

            val dashboardResult = dashboardDeferred.await()
            val recordsResult = recordsDeferred.await()

            _exportState.value = when {
                dashboardResult is Resource.Error -> Resource.Error(dashboardResult.message)
                recordsResult is Resource.Error -> Resource.Error(recordsResult.message)
                dashboardResult is Resource.Success && recordsResult is Resource.Success -> {
                    Resource.Success(
                        ExportPayload(
                            format = format,
                            dashboard = dashboardResult.data,
                            records = recordsResult.data
                        )
                    )
                }
                else -> Resource.Error("Failed to prepare attendance export")
            }
        }
    }

    fun clearExportState() {
        _exportState.value = null
    }
}
