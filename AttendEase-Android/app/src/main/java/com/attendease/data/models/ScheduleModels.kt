package com.attendease.data.models

data class ScheduleSlotDto(
    val _id: String,
    val userId: String,
    val semesterId: String,
    val subjectId: String,
    val subject: SubjectSummaryDto? = null,
    val dayOfWeek: Int,
    val dayName: String,
    val startTime: String,
    val endTime: String,
    val sessionType: String = "Lecture",
    val classCount: Int = 1,
    val room: String = "",
    val faculty: String = "",
    val isMarked: Boolean = false,
    val markedStatus: String? = null,
    val attendanceRecordId: String? = null
)

data class TodayScheduleDto(
    val date: String,
    val dayOfWeek: Int,
    val dayName: String,
    val slots: List<ScheduleSlotDto> = emptyList()
)

data class ScheduleListData(
    val semester: SemesterDto? = null,
    val slots: List<ScheduleSlotDto> = emptyList()
)

data class ScheduleSingleData(
    val slot: ScheduleSlotDto
)

data class ScheduleImportData(
    val importedCount: Int,
    val subjectsCreated: Int,
    val semester: SemesterDto? = null
)

data class CreateScheduleSlotRequest(
    val semesterId: String? = null,
    val subjectId: String,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val sessionType: String = "Lecture",
    val classCount: Int = 1,
    val room: String = "",
    val faculty: String = ""
)

data class UpdateScheduleSlotRequest(
    val subjectId: String? = null,
    val dayOfWeek: Int? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val sessionType: String? = null,
    val room: String? = null,
    val faculty: String? = null
)

data class ImportScheduleSlotRequest(
    val day: String,
    val startTime: String,
    val endTime: String,
    val subjectCode: String,
    val subjectName: String,
    val sessionType: String = "Lecture",
    val classCount: Int = 1,
    val room: String = "",
    val faculty: String = ""
)

data class ImportScheduleRequest(
    val semesterId: String? = null,
    val replaceExisting: Boolean = true,
    val slots: List<ImportScheduleSlotRequest>
)
