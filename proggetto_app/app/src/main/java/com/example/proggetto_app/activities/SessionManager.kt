package com.example.proggetto_app.activities

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.Timestamp
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class SessionManager(context: Context) {
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_LOGGED_IN = "isLoggedIn"
        private const val KEY_USER_EMAIL = "userEmail"
        private const val KEY_USER_TYPE = "userType"
        private const val KEY_USERNAME = "username"
        private const val KEY_USERNAME_RECEIVER = "usernameReceiver"
        private const val KEY_LAST_CHECKED_TIME = "lastCheckedTime"
    }

    // Simplified version (drops nanoseconds)
    fun setLastCheckedTime(time: LocalDateTime) {
        val seconds = time.atZone(ZoneId.systemDefault()).toEpochSecond()
        sharedPreferences.edit()
            .putLong(KEY_LAST_CHECKED_TIME, seconds)
            .apply()
    }

    fun getLastCheckedTime(): LocalDateTime {
        val seconds = sharedPreferences.getLong(KEY_LAST_CHECKED_TIME, 0L)
        return if (seconds > 0) {
            Instant.ofEpochSecond(seconds)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
        } else {
            LocalDateTime.now()
        }
    }
    // Set login status
    fun setLoggedIn(isLoggedIn: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply()
    }

    // Check if user is logged in
    fun isLoggedIn(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    // Set user email
    fun setUserEmail(email: String) {
        sharedPreferences.edit().putString(KEY_USER_EMAIL, email).apply()
    }

    // Get user email
    fun getUserEmail(): String? {
        return sharedPreferences.getString(KEY_USER_EMAIL, null)
    }

    // Set user type
    fun setUserType(userType: String) {
        sharedPreferences.edit().putString(KEY_USER_TYPE, userType).apply()
    }

    // Get user type
    fun getUserType(): String? {
        return sharedPreferences.getString(KEY_USER_TYPE, null)
    }

    // Set username
    fun setUsername(username: String) {
        sharedPreferences.edit().putString(KEY_USERNAME, username).apply()
    }

    fun setUsernameReceiver(username: String) {
        sharedPreferences.edit().putString(KEY_USERNAME_RECEIVER, username).apply()
    }

    // Get username
    fun getUsername(): String? {
        return sharedPreferences.getString(KEY_USERNAME, null)
    }

    // Clear all session data (for logout)
    fun clearSession() {
        sharedPreferences.edit().clear().apply()
    }

    // Check if we have a valid session
    fun isValidSession(): Boolean {
        return isLoggedIn() && getUserEmail() != null && getUserType() != null
    }

    fun getUserNameReceiver(): String?{
        return sharedPreferences.getString(KEY_USERNAME_RECEIVER, null)
    }
}