package com.attendease.utils

import com.attendease.data.models.ApiErrorResponse
import com.attendease.data.repository.Resource
import com.google.gson.Gson
import retrofit2.Response
import java.io.IOException

object NetworkUtils {
    private val gson = Gson()

    suspend fun <T, R> safeApiCall(
        apiCall: suspend () -> Response<T>,
        transform: (T) -> R
    ): Resource<R> {
        return try {
            val response = apiCall()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Resource.Success(transform(body))
                } else {
                    Resource.Error("Empty response from server")
                }
            } else {
                val errBody = response.errorBody()?.string()
                val parsedMessage = parseErrorMessage(errBody)
                val fallback = when (response.code()) {
                    429 -> "Too many requests right now. Please wait a moment and try again."
                    502, 503, 504 -> "Server is waking up from sleep. Please wait a few seconds and refresh."
                    else -> "Request failed (${response.code()})"
                }
                Resource.Error(parsedMessage ?: fallback, response.code())
            }
        } catch (_: IOException) {
            Resource.Error("Unable to reach server. Check your internet connection and backend URL.")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Unexpected error occurred")
        }
    }

    private fun parseErrorMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            gson.fromJson(raw, ApiErrorResponse::class.java)?.message
        } catch (_: Exception) {
            null
        }
    }
}
