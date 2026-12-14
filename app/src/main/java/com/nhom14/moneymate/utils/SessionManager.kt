package com.nhom14.moneymate.utils

import android.content.Context

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("money_mate_session", Context.MODE_PRIVATE)

    var loggedInUserId: Long
        get() = prefs.getLong(KEY_USER_ID, -1L)
        set(value) = prefs.edit().putLong(KEY_USER_ID, value).apply()

    var rememberMe: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER_ME, true)
        set(value) = prefs.edit().putBoolean(KEY_REMEMBER_ME, value).apply()

    fun isLoggedIn(): Boolean = loggedInUserId > 0L

    fun saveSession(userId: Long, remember: Boolean) {
        prefs.edit()
            .putLong(KEY_USER_ID, userId)
            .putBoolean(KEY_REMEMBER_ME, remember)
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .apply()
    }

    companion object {
        private const val KEY_USER_ID = "logged_in_user_id"
        private const val KEY_REMEMBER_ME = "remember_me"
    }
}
