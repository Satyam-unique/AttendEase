package com.attendease.data.api

import com.attendease.utils.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager,
    private val onUnauthorized: () -> Unit
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath

        val isPublicAuthRoute = path.endsWith("/api/auth/login") ||
            path.endsWith("/api/auth/register") ||
            path.endsWith("/api/health")

        val requestBuilder = originalRequest.newBuilder()
            .header("Accept", "application/json")

        if (!isPublicAuthRoute) {
            val token = sessionManager.getToken()
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
        }

        val response = chain.proceed(requestBuilder.build())
        if (response.code == 401 && !isPublicAuthRoute) {
            sessionManager.clearSession()
            onUnauthorized()
        }
        return response
    }
}
