package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.AttendanceRecordDto
import com.attendease.data.models.SubjectDto
import com.attendease.data.repository.AttendanceRepository
import com.attendease.data.repository.Resource
import com.attendease.data.repository.SubjectRepository
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val attendanceRepository: AttendanceRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val _recordsState = MutableLiveData<Resource<List<AttendanceRecordDto>>>()
    val recordsState: LiveData<Resource<List<AttendanceRecordDto>>> = _recordsState

    private val _subjectsState = MutableLiveData<Resource<List<SubjectDto>>>()
    val subjectsState: LiveData<Resource<List<SubjectDto>>> = _subjectsState

    private val _mutationState = MutableLiveData<Resource<String>?>()
    val mutationState: LiveData<Resource<String>?> = _mutationState

    fun loadSubjects() {
        viewModelScope.launch {
            _subjectsState.value = subjectRepository.getSubjects()
        }
    }

    fun loadAttendance(
        subjectId: String? = null,
        date: String? = null,
        month: String? = null
    ) {
        _recordsState.value = Resource.Loading
        viewModelScope.launch {
            _recordsState.value = attendanceRepository.getAttendance(
                subjectId = subjectId,
                date = date,
                month = month
            )
        }
    }

    fun updateAttendanceStatus(id: String, newStatus: String, reloadAction: () -> Unit) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = attendanceRepository.updateAttendance(id, newStatus)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Attendance updated to $newStatus")
                    reloadAction()
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun deleteAttendance(id: String, reloadAction: () -> Unit) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = attendanceRepository.deleteAttendance(id)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Attendance record deleted")
                    reloadAction()
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun clearMutationState() {
        _mutationState.value = null
    }
}
