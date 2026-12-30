package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.DashboardData
import com.attendease.data.models.UserDto
import com.attendease.data.repository.AttendanceRepository
import com.attendease.data.repository.AuthRepository
import com.attendease.data.repository.DashboardRepository
import com.attendease.data.repository.Resource
import com.attendease.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val authRepository: AuthRepository,
    private val attendanceRepository: AttendanceRepository
) : ViewModel() {

    private val _dashboardState = MutableLiveData<Resource<DashboardData>>()
    val dashboardState: LiveData<Resource<DashboardData>> = _dashboardState

    private val _cachedDashboard = MutableLiveData<DashboardData?>()
    val cachedDashboard: LiveData<DashboardData?> = _cachedDashboard

    private val _markSlotState = MutableLiveData<Resource<String>?>()
    val markSlotState: LiveData<Resource<String>?> = _markSlotState

    fun loadCachedDashboard(todayIso: String = DateUtils.todayIso()) {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) {
                dashboardRepository.getCachedDashboard(todayIso)
            }
            if (cached != null && _dashboardState.value !is Resource.Success) {
                _cachedDashboard.value = cached
            }
        }
    }

    fun loadDashboard(
        semesterId: String? = null,
        date: String = DateUtils.todayIso(),
        force: Boolean = false
    ) {
        if (!force && _dashboardState.value is Resource.Loading) return
        _dashboardState.value = Resource.Loading
        viewModelScope.launch {
            _dashboardState.value = dashboardRepository.getDashboard(semesterId, date)
        }
    }

    fun markScheduledClass(scheduleSlotId: String, date: String, status: String) {
        _markSlotState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = attendanceRepository.markScheduledSlot(scheduleSlotId, date, status)) {
                is Resource.Success -> {
                    val label = if (status == "Cancelled") "Cancelled" else status
                    _markSlotState.value = Resource.Success("Marked $label. Edit anytime in Manage Attendance.")
                    loadDashboard(date = date, force = true)
                }
                is Resource.Error -> {
                    _markSlotState.value = Resource.Error(res.message, res.code)
                    loadDashboard(date = date, force = true)
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun clearMarkSlotState() {
        _markSlotState.value = null
    }

    fun getCachedUser(): UserDto? = authRepository.getCachedUser()
}
