package com.attendease.data.api

import com.attendease.data.models.ApiResponse
import com.attendease.data.models.AttendanceBatchData
import com.attendease.data.models.AttendanceListData
import com.attendease.data.models.AttendanceSingleData
import com.attendease.data.models.AuthData
import com.attendease.data.models.CreateScheduleSlotRequest
import com.attendease.data.models.CreateSemesterRequest
import com.attendease.data.models.CreateSubjectRequest
import com.attendease.data.models.DashboardData
import com.attendease.data.models.ImportScheduleRequest
import com.attendease.data.models.LoginRequest
import com.attendease.data.models.MarkAttendanceRequest
import com.attendease.data.models.RegisterRequest
import com.attendease.data.models.ScheduleImportData
import com.attendease.data.models.ScheduleListData
import com.attendease.data.models.ScheduleSingleData
import com.attendease.data.models.SemesterListData
import com.attendease.data.models.SemesterSingleData
import com.attendease.data.models.SubjectDetailData
import com.attendease.data.models.SubjectListData
import com.attendease.data.models.SubjectSingleData
import com.attendease.data.models.TodayScheduleDto
import com.attendease.data.models.UpdateAttendanceRequest
import com.attendease.data.models.UpdateProfileRequest
import com.attendease.data.models.UpdateScheduleSlotRequest
import com.attendease.data.models.UpdateSemesterRequest
import com.attendease.data.models.UpdateSubjectRequest
import com.attendease.data.models.UserProfileData
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // Authentication
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<AuthData>>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthData>>

    @GET("api/auth/me")
    suspend fun getMe(): Response<ApiResponse<UserProfileData>>

    // User profile
    @GET("api/users/profile")
    suspend fun getProfile(): Response<ApiResponse<UserProfileData>>

    @PUT("api/users/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<ApiResponse<UserProfileData>>

    // Semesters
    @GET("api/semesters")
    suspend fun getSemesters(): Response<ApiResponse<SemesterListData>>

    @POST("api/semesters")
    suspend fun createSemester(@Body request: CreateSemesterRequest): Response<ApiResponse<SemesterSingleData>>

    @PUT("api/semesters/{id}")
    suspend fun updateSemester(
        @Path("id") id: String,
        @Body request: UpdateSemesterRequest
    ): Response<ApiResponse<SemesterSingleData>>

    @DELETE("api/semesters/{id}")
    suspend fun deleteSemester(@Path("id") id: String): Response<ApiResponse<Map<String, String>>>

    @PATCH("api/semesters/{id}/activate")
    suspend fun activateSemester(@Path("id") id: String): Response<ApiResponse<SemesterSingleData>>

    // Subjects
    @GET("api/subjects")
    suspend fun getSubjects(
        @Query("semesterId") semesterId: String? = null
    ): Response<ApiResponse<SubjectListData>>

    @POST("api/subjects")
    suspend fun createSubject(@Body request: CreateSubjectRequest): Response<ApiResponse<SubjectSingleData>>

    @PUT("api/subjects/{id}")
    suspend fun updateSubject(
        @Path("id") id: String,
        @Body request: UpdateSubjectRequest
    ): Response<ApiResponse<SubjectSingleData>>

    @DELETE("api/subjects/{id}")
    suspend fun deleteSubject(@Path("id") id: String): Response<ApiResponse<Map<String, String>>>

    // Attendance
    @GET("api/attendance")
    suspend fun getAttendance(
        @Query("semesterId") semesterId: String? = null,
        @Query("subjectId") subjectId: String? = null,
        @Query("date") date: String? = null,
        @Query("month") month: String? = null,
        @Query("status") status: String? = null,
        @Query("all") all: String? = null
    ): Response<ApiResponse<AttendanceListData>>

    @POST("api/attendance")
    suspend fun markAttendance(
        @Body request: MarkAttendanceRequest
    ): Response<ApiResponse<AttendanceBatchData>>

    @PUT("api/attendance/{id}")
    suspend fun updateAttendance(
        @Path("id") id: String,
        @Body request: UpdateAttendanceRequest
    ): Response<ApiResponse<AttendanceSingleData>>

    @DELETE("api/attendance/{id}")
    suspend fun deleteAttendance(@Path("id") id: String): Response<ApiResponse<Map<String, String>>>

    // Dashboard
    @GET("api/dashboard")
    suspend fun getDashboard(
        @Query("semesterId") semesterId: String? = null,
        @Query("date") date: String? = null
    ): Response<ApiResponse<DashboardData>>

    @GET("api/dashboard/subjects/{subjectId}")
    suspend fun getSubjectDashboard(
        @Path("subjectId") subjectId: String
    ): Response<ApiResponse<SubjectDetailData>>

    // Schedule / Timetable
    @GET("api/schedule")
    suspend fun getSchedule(
        @Query("semesterId") semesterId: String? = null,
        @Query("dayOfWeek") dayOfWeek: Int? = null
    ): Response<ApiResponse<ScheduleListData>>

    @GET("api/schedule/today")
    suspend fun getTodaySchedule(
        @Query("date") date: String? = null,
        @Query("semesterId") semesterId: String? = null
    ): Response<ApiResponse<TodayScheduleDto>>

    @POST("api/schedule")
    suspend fun createScheduleSlot(
        @Body request: CreateScheduleSlotRequest
    ): Response<ApiResponse<ScheduleSingleData>>

    @POST("api/schedule/import")
    suspend fun importSchedule(
        @Body request: ImportScheduleRequest
    ): Response<ApiResponse<ScheduleImportData>>

    @PUT("api/schedule/{id}")
    suspend fun updateScheduleSlot(
        @Path("id") id: String,
        @Body request: UpdateScheduleSlotRequest
    ): Response<ApiResponse<ScheduleSingleData>>

    @DELETE("api/schedule/{id}")
    suspend fun deleteScheduleSlot(@Path("id") id: String): Response<ApiResponse<Map<String, String>>>
}
