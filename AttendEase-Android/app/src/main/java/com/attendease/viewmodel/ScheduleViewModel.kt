package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.CreateScheduleSlotRequest
import com.attendease.data.models.ImportScheduleSlotRequest
import com.attendease.data.models.ScheduleSlotDto
import com.attendease.data.models.SubjectDto
import com.attendease.data.models.UpdateScheduleSlotRequest
import com.attendease.data.repository.Resource
import com.attendease.data.repository.ScheduleRepository
import com.attendease.data.repository.SubjectRepository
import kotlinx.coroutines.launch

class ScheduleViewModel(
    private val scheduleRepository: ScheduleRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val _slotsState = MutableLiveData<Resource<List<ScheduleSlotDto>>>()
    val slotsState: LiveData<Resource<List<ScheduleSlotDto>>> = _slotsState

    private val _subjectsState = MutableLiveData<Resource<List<SubjectDto>>>()
    val subjectsState: LiveData<Resource<List<SubjectDto>>> = _subjectsState

    private val _mutationState = MutableLiveData<Resource<String>?>()
    val mutationState: LiveData<Resource<String>?> = _mutationState

    fun loadScheduleAndSubjects() {
        _slotsState.value = Resource.Loading
        viewModelScope.launch {
            _subjectsState.value = subjectRepository.getSubjects()
            _slotsState.value = scheduleRepository.getWeeklySchedule()
        }
    }

    fun addSlot(request: CreateScheduleSlotRequest) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = scheduleRepository.createSlot(request)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Class slot added to schedule")
                    loadScheduleAndSubjects()
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun updateSlot(id: String, request: UpdateScheduleSlotRequest) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = scheduleRepository.updateSlot(id, request)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Class slot updated")
                    loadScheduleAndSubjects()
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun deleteSlot(id: String) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = scheduleRepository.deleteSlot(id)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Class slot removed")
                    loadScheduleAndSubjects()
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun importSchedule(slots: List<ImportScheduleSlotRequest>, replaceExisting: Boolean = true) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = scheduleRepository.importSchedule(slots, replaceExisting = replaceExisting)) {
                is Resource.Success -> {
                    val data = res.data
                    _mutationState.value = Resource.Success(
                        "Imported ${data.importedCount} classes (${data.subjectsCreated} subjects added)"
                    )
                    loadScheduleAndSubjects()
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
