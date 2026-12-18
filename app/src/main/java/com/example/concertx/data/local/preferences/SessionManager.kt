package com.example.concertx.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

private const val PREFERENCES_NAME = "session"
private const val KEY_USER_ID = "user_id"

class SessionManager(context: Context) {

    private val preferences: SharedPreferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun start(userId: Long) {
        preferences.edit { putLong(KEY_USER_ID, userId) }
    }

    fun getCurrentUserId(): Long {
        return preferences.getLong(KEY_USER_ID, -1L)
    }

    fun clear() {
        preferences.edit { remove(KEY_USER_ID) }
    }
}
