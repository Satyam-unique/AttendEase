package com.attendease.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.attendease.data.models.UserDto
import com.google.gson.Gson

class SessionManager(context: Context) {

    private val appContext = context.applicationContext
    private val gson = Gson()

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

    fun saveSession(token: String, user: UserDto) {
        securePrefs.edit()
            .putString(KEY_JWT_TOKEN, token)
            .putString(KEY_USER_JSON, gson.toJson(user))
            .apply()
    }

    fun saveUser(user: UserDto) {
        securePrefs.edit()
            .putString(KEY_USER_JSON, gson.toJson(user))
            .apply()
    }

    fun getToken(): String? {
        return securePrefs.getString(KEY_JWT_TOKEN, null)
    }

    fun getUser(): UserDto? {
        val json = securePrefs.getString(KEY_USER_JSON, null) ?: return null
        return try {
            gson.fromJson(json, UserDto::class.java)
        } catch (_: Exception) {
            null
        }
    }

    fun isLoggedIn(): Boolean {
        return !getToken().isNullOrBlank()
    }

    fun clearSession() {
        securePrefs.edit()
            .remove(KEY_JWT_TOKEN)
            .remove(KEY_USER_JSON)
            .apply()
    }

    companion object {
        private const val SECURE_PREFS_NAME = "attendease_secure_prefs"
        private const val KEY_JWT_TOKEN = "jwt_token"
        private const val KEY_USER_JSON = "user_json"
    }
}
