package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.AttendanceRecordDto
import com.attendease.data.models.ClassEntryRequest
import com.attendease.data.models.SubjectDto
import com.attendease.data.repository.AttendanceRepository
import com.attendease.data.repository.Resource
import com.attendease.data.repository.SubjectRepository
import kotlinx.coroutines.launch

class MarkAttendanceViewModel(
    private val subjectRepository: SubjectRepository,
    private val attendanceRepository: AttendanceRepository
) : ViewModel() {

    private val _subjectsState = MutableLiveData<Resource<List<SubjectDto>>>()
    val subjectsState: LiveData<Resource<List<SubjectDto>>> = _subjectsState

    private val _existingForDateState = MutableLiveData<Resource<List<AttendanceRecordDto>>>()
    val existingForDateState: LiveData<Resource<List<AttendanceRecordDto>>> = _existingForDateState

    private val _submitState = MutableLiveData<Resource<List<AttendanceRecordDto>>?>()
    val submitState: LiveData<Resource<List<AttendanceRecordDto>>?> = _submitState

    private val _editState = MutableLiveData<Resource<AttendanceRecordDto>?>()
    val editState: LiveData<Resource<AttendanceRecordDto>?> = _editState

    fun loadSubjects() {
        _subjectsState.value = Resource.Loading
        viewModelScope.launch {
            _subjectsState.value = subjectRepository.getSubjects()
        }
    }

    fun loadExistingForDate(subjectId: String, date: String) {
        _existingForDateState.value = Resource.Loading
        viewModelScope.launch {
            _existingForDateState.value = attendanceRepository.getAttendance(
                subjectId = subjectId,
                date = date
            )
        }
    }

    fun submitAttendance(subjectId: String, date: String, classes: List<ClassEntryRequest>) {
        _submitState.value = Resource.Loading
        viewModelScope.launch {
            _submitState.value = attendanceRepository.markAttendance(subjectId, date, classes)
        }
    }

    fun updateExistingRecord(recordId: String, newStatus: String) {
        _editState.value = Resource.Loading
        viewModelScope.launch {
            _editState.value = attendanceRepository.updateAttendance(recordId, newStatus)
        }
    }

    fun clearSubmitState() {
        _submitState.value = null
    }

    fun clearEditState() {
        _editState.value = null
    }
}
