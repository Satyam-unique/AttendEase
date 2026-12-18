package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.DashboardData
import com.attendease.data.models.UserDto
import com.attendease.data.repository.AuthRepository
import com.attendease.data.repository.DashboardRepository
import com.attendease.data.repository.Resource
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _dashboardState = MutableLiveData<Resource<DashboardData>>()
    val dashboardState: LiveData<Resource<DashboardData>> = _dashboardState

    fun loadDashboard(semesterId: String? = null) {
        _dashboardState.value = Resource.Loading
        viewModelScope.launch {
            _dashboardState.value = dashboardRepository.getDashboard(semesterId)
        }
    }

    fun getCachedUser(): UserDto? = authRepository.getCachedUser()
}
