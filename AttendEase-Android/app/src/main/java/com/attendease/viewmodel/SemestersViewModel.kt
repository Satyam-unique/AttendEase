package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.SemesterDto
import com.attendease.data.repository.Resource
import com.attendease.data.repository.SemesterRepository
import kotlinx.coroutines.launch

class SemestersViewModel(private val semesterRepository: SemesterRepository) : ViewModel() {

    private val _semestersState = MutableLiveData<Resource<List<SemesterDto>>>()
    val semestersState: LiveData<Resource<List<SemesterDto>>> = _semestersState

    private val _mutationState = MutableLiveData<Resource<String>?>()
    val mutationState: LiveData<Resource<String>?> = _mutationState

    fun loadSemesters() {
        _semestersState.value = Resource.Loading
        viewModelScope.launch {
            _semestersState.value = semesterRepository.getSemesters()
        }
    }

    fun createSemester(number: Int, academicYear: String, activate: Boolean) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = semesterRepository.createSemester(number, academicYear, activate)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Semester created")
                    loadSemesters()
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun updateSemester(id: String, number: Int, academicYear: String) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = semesterRepository.updateSemester(id, number, academicYear)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Semester updated")
                    loadSemesters()
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun activateSemester(id: String) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = semesterRepository.activateSemester(id)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Active semester switched")
                    loadSemesters()
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun deleteSemester(id: String) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = semesterRepository.deleteSemester(id)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Semester deleted")
                    loadSemesters()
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
