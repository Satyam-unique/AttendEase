package com.attendease

import android.app.Application
import com.attendease.data.api.ApiService
import com.attendease.data.api.RetrofitClient
import com.attendease.data.repository.AttendanceRepository
import com.attendease.data.repository.AuthRepository
import com.attendease.data.repository.DashboardRepository
import com.attendease.data.repository.ScheduleRepository
import com.attendease.data.repository.SemesterRepository
import com.attendease.data.repository.SubjectRepository
import com.attendease.utils.SessionManager
import com.attendease.utils.ThemeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class AttendEaseApp : Application() {

    lateinit var sessionManager: SessionManager
        private set
    lateinit var apiService: ApiService
        private set

    lateinit var authRepository: AuthRepository
        private set
    lateinit var semesterRepository: SemesterRepository
        private set
    lateinit var subjectRepository: SubjectRepository
        private set
    lateinit var attendanceRepository: AttendanceRepository
        private set
    lateinit var dashboardRepository: DashboardRepository
        private set
    lateinit var scheduleRepository: ScheduleRepository
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _sessionExpiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpiredEvents: SharedFlow<Unit> = _sessionExpiredEvents.asSharedFlow()

    override fun onCreate() {
        super.onCreate()
        ThemeManager.applySavedTheme(this)

        sessionManager = SessionManager(this)
        applicationScope.launch {
            sessionManager.preload()
        }
        apiService = RetrofitClient.createApiService(sessionManager) {
            _sessionExpiredEvents.tryEmit(Unit)
        }

        authRepository = AuthRepository(apiService, sessionManager)
        semesterRepository = SemesterRepository(apiService)
        subjectRepository = SubjectRepository(apiService)
        attendanceRepository = AttendanceRepository(apiService)
        dashboardRepository = DashboardRepository(apiService, sessionManager)
        scheduleRepository = ScheduleRepository(apiService)
    }
}
