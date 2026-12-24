package com.attendease.data.models

data class CalculatorMetricsDto(
    val currentPercentage: Double?,
    val targetPercentage: Int,
    val classesNeeded: Int?,
    val canMiss: Int,
    val isTargetAchieved: Boolean,
    val isTargetReachable: Boolean
)

data class OverallStatsDto(
    val presentClasses: Int,
    val absentClasses: Int,
    val totalClasses: Int,
    val attendancePercentage: Double?,
    val status: String,
    val calculator: CalculatorMetricsDto
)

data class SubjectDashboardCardDto(
    val _id: String,
    val userId: String,
    val semesterId: String,
    val subjectName: String,
    val subjectCode: String,
    val subjectType: String,
    val presentClasses: Int,
    val absentClasses: Int,
    val totalClasses: Int,
    val attendancePercentage: Double?,
    val status: String,
    val calculator: CalculatorMetricsDto
)

data class WarningDto(
    val subjectId: String,
    val subjectName: String,
    val subjectCode: String,
    val attendancePercentage: Double,
    val targetPercentage: Int,
    val classesNeeded: Int?,
    val isTargetReachable: Boolean
)

data class DashboardData(
    val user: UserDto,
    val activeSemester: SemesterDto?,
    val overall: OverallStatsDto,
    val subjects: List<SubjectDashboardCardDto>,
    val warnings: List<WarningDto>,
    val todaySchedule: TodayScheduleDto? = null
)

data class SubjectDetailData(
    val subject: SubjectDashboardCardDto,
    val records: List<AttendanceRecordDto>
)
