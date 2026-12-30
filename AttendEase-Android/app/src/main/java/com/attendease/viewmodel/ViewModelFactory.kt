package com.attendease.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.attendease.AttendEaseApp

class ViewModelFactory(private val app: AttendEaseApp) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                AuthViewModel(app.authRepository) as T
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(
                    app.dashboardRepository,
                    app.authRepository,
                    app.attendanceRepository
                ) as T
            modelClass.isAssignableFrom(ScheduleViewModel::class.java) ->
                ScheduleViewModel(app.scheduleRepository, app.subjectRepository) as T
            modelClass.isAssignableFrom(MarkAttendanceViewModel::class.java) ->
                MarkAttendanceViewModel(app.subjectRepository, app.attendanceRepository) as T
            modelClass.isAssignableFrom(SubjectsViewModel::class.java) ->
                SubjectsViewModel(app.subjectRepository, app.semesterRepository) as T
            modelClass.isAssignableFrom(SemestersViewModel::class.java) ->
                SemestersViewModel(app.semesterRepository) as T
            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(app.attendanceRepository, app.subjectRepository) as T
            modelClass.isAssignableFrom(CalculatorViewModel::class.java) ->
                CalculatorViewModel(app.dashboardRepository, app.authRepository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(app.authRepository) as T
            modelClass.isAssignableFrom(ExportViewModel::class.java) ->
                ExportViewModel(app.dashboardRepository, app.attendanceRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
