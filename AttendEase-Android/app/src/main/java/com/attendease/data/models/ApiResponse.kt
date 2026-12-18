package com.attendease.data.models

data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?
)

data class ApiErrorResponse(
    val success: Boolean = false,
    val message: String = "Request failed"
)
