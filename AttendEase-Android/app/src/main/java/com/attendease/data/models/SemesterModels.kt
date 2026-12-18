package com.attendease.data.models

data class SemesterDto(
    val _id: String,
    val userId: String,
    val semesterNumber: Int,
    val academicYear: String,
    val isActive: Boolean,
    val subjectCount: Int = 0
)

data class SemesterListData(
    val semesters: List<SemesterDto>
)

data class SemesterSingleData(
    val semester: SemesterDto
)

data class CreateSemesterRequest(
    val semesterNumber: Int,
    val academicYear: String,
    val isActive: Boolean? = null
)

data class UpdateSemesterRequest(
    val semesterNumber: Int? = null,
    val academicYear: String? = null,
    val isActive: Boolean? = null
)
