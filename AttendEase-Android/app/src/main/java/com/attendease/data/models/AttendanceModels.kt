package com.attendease.data.models

data class SubjectSummaryDto(
    val _id: String,
    val subjectName: String,
    val subjectCode: String,
    val subjectType: String
)

data class AttendanceRecordDto(
    val _id: String,
    val userId: String,
    val semesterId: String,
    val subjectId: String,
    val scheduleSlotId: String? = null,
    val subject: SubjectSummaryDto? = null,
    val date: String,
    val classNumber: Int,
    val classCount: Int = 1,
    val status: String
)

data class AttendanceListData(
    val records: List<AttendanceRecordDto>
)

data class AttendanceSingleData(
    val record: AttendanceRecordDto
)

data class AttendanceBatchData(
    val records: List<AttendanceRecordDto>
)

data class ClassEntryRequest(
    val classNumber: Int,
    val status: String
)

data class MarkAttendanceRequest(
    val subjectId: String? = null,
    val scheduleSlotId: String? = null,
    val date: String,
    val status: String? = null,
    val classes: List<ClassEntryRequest>? = null
)

data class UpdateAttendanceRequest(
    val status: String? = null,
    val date: String? = null,
    val classNumber: Int? = null
)
