package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.SemesterDto
import com.attendease.data.models.SubjectDto
import com.attendease.data.repository.Resource
import com.attendease.data.repository.SemesterRepository
import com.attendease.data.repository.SubjectRepository
import kotlinx.coroutines.launch

class SubjectsViewModel(
    private val subjectRepository: SubjectRepository,
    private val semesterRepository: SemesterRepository
) : ViewModel() {

    private val _subjectsState = MutableLiveData<Resource<List<SubjectDto>>>()
    val subjectsState: LiveData<Resource<List<SubjectDto>>> = _subjectsState

    private val _semestersState = MutableLiveData<Resource<List<SemesterDto>>>()
    val semestersState: LiveData<Resource<List<SemesterDto>>> = _semestersState

    private val _mutationState = MutableLiveData<Resource<String>?>()
    val mutationState: LiveData<Resource<String>?> = _mutationState

    fun loadData(semesterId: String? = null) {
        _subjectsState.value = Resource.Loading
        viewModelScope.launch {
            _semestersState.value = semesterRepository.getSemesters()
            _subjectsState.value = subjectRepository.getSubjects(semesterId)
        }
    }

    fun createSubject(semesterId: String?, name: String, code: String, type: String) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = subjectRepository.createSubject(semesterId, name, code, type)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Subject added successfully")
                    loadData(semesterId)
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun updateSubject(id: String, name: String, code: String, type: String, semesterId: String? = null) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = subjectRepository.updateSubject(id, name, code, type)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Subject updated successfully")
                    loadData(semesterId)
                }
                is Resource.Error -> _mutationState.value = Resource.Error(res.message, res.code)
                is Resource.Loading -> Unit
            }
        }
    }

    fun deleteSubject(id: String, semesterId: String? = null) {
        _mutationState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = subjectRepository.deleteSubject(id)) {
                is Resource.Success -> {
                    _mutationState.value = Resource.Success("Subject deleted")
                    loadData(semesterId)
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
