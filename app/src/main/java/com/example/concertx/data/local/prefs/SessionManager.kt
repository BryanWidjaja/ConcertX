package com.example.concertx.data.local.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.concertx.data.local.dao.UserDao

class SessionManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREF_NAME,
        Context.MODE_PRIVATE,
    )

    companion object {
        private const val PREF_NAME = "session"
        private const val KEY_USER_ID = "user_id"
    }

    fun start(userId: Long) {
        prefs.edit { putLong(KEY_USER_ID, userId) }
    }

    fun current(): Long {
        return prefs.getLong(KEY_USER_ID, -1L)
    }

    fun clear() {
        prefs.edit { remove(KEY_USER_ID) }
    }

    fun isValid(userDao: UserDao): Boolean {
        val userId = current()
        if (userId == -1L) {
            return false
        }
        return userDao.findById(userId) != null
    }
}
