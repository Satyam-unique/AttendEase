package com.attendease.data.models

data class SubjectDto(
    val _id: String,
    val userId: String,
    val semesterId: String,
    val subjectName: String,
    val subjectCode: String,
    val subjectType: String,
    val totalClasses: Int = 0,
    val presentClasses: Int = 0,
    val absentClasses: Int = 0,
    val attendancePercentage: Double? = null
)

data class SubjectListData(
    val subjects: List<SubjectDto>
)

data class SubjectSingleData(
    val subject: SubjectDto
)

data class CreateSubjectRequest(
    val semesterId: String? = null,
    val subjectName: String,
    val subjectCode: String,
    val subjectType: String
)

data class UpdateSubjectRequest(
    val subjectName: String? = null,
    val subjectCode: String? = null,
    val subjectType: String? = null
)
