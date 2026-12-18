package com.attendease.data.models

data class RegisterRequest(
    val name: String,
    val email: String,
    val studentId: String,
    val password: String,
    val confirmPassword: String,
    val college: String,
    val course: String
)

data class LoginRequest(
    val identifier: String,
    val password: String
)

data class UpdateProfileRequest(
    val name: String? = null,
    val college: String? = null,
    val course: String? = null,
    val attendanceTarget: Int? = null
)

data class UserDto(
    val _id: String,
    val name: String,
    val email: String,
    val studentId: String,
    val college: String,
    val course: String,
    val attendanceTarget: Int = 75
)

data class AuthData(
    val token: String,
    val user: UserDto
)

data class UserProfileData(
    val user: UserDto
)
