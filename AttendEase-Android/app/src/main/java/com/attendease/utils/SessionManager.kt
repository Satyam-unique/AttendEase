package com.attendease.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.attendease.data.models.DashboardData
import com.attendease.data.models.UserDto
import com.google.gson.Gson

class SessionManager(context: Context) {

    private val appContext = context.applicationContext
    private val gson = Gson()
    private val prefsLock = Any()

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedUser: UserDto? = null

    @Volatile
    private var tokenLoaded = false

    @Volatile
    private var userLoaded = false

    private val securePrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val dashboardCachePrefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(DASHBOARD_CACHE_PREFS, Context.MODE_PRIVATE)
    }

    /**
     * Warms up Keystore-backed EncryptedSharedPreferences and caches session values in memory.
     * Intended to be called on Dispatchers.IO during Application.onCreate().
     */
    fun preload() {
        synchronized(prefsLock) {
            if (!tokenLoaded) {
                cachedToken = securePrefs.getString(KEY_JWT_TOKEN, null)
                tokenLoaded = true
            }
            if (!userLoaded) {
                cachedUser = parseUser(securePrefs.getString(KEY_USER_JSON, null))
                userLoaded = true
            }
            dashboardCachePrefs.contains(KEY_DASHBOARD_JSON)
        }
    }

    fun saveSession(token: String, user: UserDto) {
        synchronized(prefsLock) {
            val previousUserId = cachedUser?._id ?: dashboardCachePrefs.getString(KEY_DASHBOARD_USER_ID, null)
            cachedToken = token
            cachedUser = user
            tokenLoaded = true
            userLoaded = true
            if (previousUserId != null && previousUserId != user._id) {
                dashboardCachePrefs.edit().clear().apply()
            }
            securePrefs.edit()
                .putString(KEY_JWT_TOKEN, token)
                .putString(KEY_USER_JSON, gson.toJson(user))
                .apply()
        }
    }

    fun saveUser(user: UserDto) {
        synchronized(prefsLock) {
            cachedUser = user
            userLoaded = true
            securePrefs.edit()
                .putString(KEY_USER_JSON, gson.toJson(user))
                .apply()
        }
    }

    fun getToken(): String? {
        if (!tokenLoaded) {
            synchronized(prefsLock) {
                if (!tokenLoaded) {
                    cachedToken = securePrefs.getString(KEY_JWT_TOKEN, null)
                    tokenLoaded = true
                }
            }
        }
        return cachedToken
    }

    fun getUser(): UserDto? {
        if (!userLoaded) {
            synchronized(prefsLock) {
                if (!userLoaded) {
                    cachedUser = parseUser(securePrefs.getString(KEY_USER_JSON, null))
                    userLoaded = true
                }
            }
        }
        return cachedUser
    }

    fun isLoggedIn(): Boolean {
        return !getToken().isNullOrBlank()
    }

    fun saveDashboardCache(data: DashboardData) {
        dashboardCachePrefs.edit()
            .putString(KEY_DASHBOARD_USER_ID, data.user._id)
            .putString(KEY_DASHBOARD_JSON, gson.toJson(data))
            .apply()
    }

    fun getCachedDashboard(todayIso: String): DashboardData? {
        if (!isLoggedIn()) return null
        val cachedUserId = dashboardCachePrefs.getString(KEY_DASHBOARD_USER_ID, null)
        val currentUserId = getUser()?._id
        if (cachedUserId != null && currentUserId != null && cachedUserId != currentUserId) {
            return null
        }
        val json = dashboardCachePrefs.getString(KEY_DASHBOARD_JSON, null) ?: return null
        return try {
            val parsed = gson.fromJson(json, DashboardData::class.java) ?: return null
            if (parsed.todaySchedule != null && parsed.todaySchedule.date != todayIso) {
                parsed.copy(todaySchedule = null)
            } else {
                parsed
            }
        } catch (_: Exception) {
            null
        }
    }

    fun clearSession() {
        synchronized(prefsLock) {
            cachedToken = null
            cachedUser = null
            tokenLoaded = true
            userLoaded = true
            securePrefs.edit()
                .remove(KEY_JWT_TOKEN)
                .remove(KEY_USER_JSON)
                .apply()
            dashboardCachePrefs.edit().clear().apply()
        }
    }

    private fun parseUser(json: String?): UserDto? {
        if (json.isNullOrBlank()) return null
        return try {
            gson.fromJson(json, UserDto::class.java)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val SECURE_PREFS_NAME = "attendease_secure_prefs"
        private const val DASHBOARD_CACHE_PREFS = "attendease_dashboard_cache"
        private const val KEY_JWT_TOKEN = "jwt_token"
        private const val KEY_USER_JSON = "user_json"
        private const val KEY_DASHBOARD_USER_ID = "dashboard_user_id"
        private const val KEY_DASHBOARD_JSON = "dashboard_json"
    }
}
