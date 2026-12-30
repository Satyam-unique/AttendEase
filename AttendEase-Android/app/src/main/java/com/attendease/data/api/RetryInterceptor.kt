package com.attendease.data.api

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Retries transient gateway responses (502/503/504) or cold-start socket resets
 * when Render wakes up from free-tier sleep, and honors short HTTP 429 Retry-After
 * cooldowns without hammering the server.
 */
class RetryInterceptor(
    private val maxRetries: Int = 3,
    private val maxRateLimitRetries: Int = 2
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var attempt = 0
        var rateLimitAttempt = 0
        var lastException: IOException? = null

        while (true) {
            var sleepMs = 0L
            try {
                val response = chain.proceed(request)
                when {
                    response.code == HTTP_TOO_MANY_REQUESTS -> {
                        val retryAfterSeconds = response.header("Retry-After")?.trim()?.toLongOrNull()
                        val waitMs = computeRateLimitDelayMs(retryAfterSeconds, rateLimitAttempt + 1)
                        if (rateLimitAttempt >= maxRateLimitRetries || waitMs == null) {
                            return response
                        }
                        response.close()
                        rateLimitAttempt++
                        sleepMs = waitMs
                    }
                    response.code in GATEWAY_RETRY_CODES && attempt < maxRetries -> {
                        response.close()
                        attempt++
                        sleepMs = 2500L * attempt
                    }
                    else -> return response
                }
            } catch (e: IOException) {
                lastException = e
                if (attempt >= maxRetries) {
                    throw e
                }
                attempt++
                sleepMs = 2500L * attempt
            }

            try {
                Thread.sleep(sleepMs)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw lastException ?: IOException("Request interrupted during retry")
            }
        }
    }

    private fun computeRateLimitDelayMs(retryAfterSeconds: Long?, nextAttempt: Int): Long? {
        if (retryAfterSeconds != null) {
            if (retryAfterSeconds > MAX_HONORED_RETRY_AFTER_SECONDS) {
                return null
            }
            return (retryAfterSeconds * 1000L).coerceIn(1500L, 10_000L)
        }
        return (2000L * nextAttempt).coerceAtMost(6000L)
    }

    companion object {
        private const val HTTP_TOO_MANY_REQUESTS = 429
        private const val MAX_HONORED_RETRY_AFTER_SECONDS = 15L
        private val GATEWAY_RETRY_CODES = setOf(502, 503, 504)
    }
}
