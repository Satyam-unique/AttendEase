package com.attendease.data.api

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Retries transient gateway responses (502/503/504) or cold-start socket resets
 * when Render wakes up from free-tier sleep.
 */
class RetryInterceptor(
    private val maxRetries: Int = 3
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var attempt = 0
        var lastException: IOException? = null

        while (attempt <= maxRetries) {
            try {
                val response = chain.proceed(request)
                if (response.code !in RETRY_STATUS_CODES || attempt == maxRetries) {
                    return response
                }
                response.close()
            } catch (e: IOException) {
                lastException = e
                if (attempt == maxRetries) {
                    throw e
                }
            }

            attempt++
            try {
                Thread.sleep(2500L * attempt)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw lastException ?: IOException("Request interrupted during retry")
            }
        }

        throw lastException ?: IOException("Request failed after retries")
    }

    companion object {
        private val RETRY_STATUS_CODES = setOf(502, 503, 504)
    }
}
