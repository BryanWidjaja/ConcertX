package com.example.concertx.data.local.preferences

import java.security.SecureRandom
import java.util.Locale

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

private const val PREFERENCES_NAME = "otp_state"
private const val KEY_USER_ID = "user_id"
private const val KEY_CODE = "code"
private const val KEY_SENT_AT_MILLIS = "sent_at_millis"
private const val KEY_RESEND_COUNT = "resend_count"
private const val CODE_UPPER_BOUND = 1_000_000
private const val EXPIRY_MILLIS = 180_000L
private const val COOLDOWN_MILLIS = 30_000L
private const val MAX_RESENDS = 3

class OtpManager(context: Context) {

    private val preferences: SharedPreferences = context.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )
    private val random = SecureRandom()

    fun issue(userId: Long): String {
        val code = generateCode()
        preferences.edit {
            putLong(KEY_USER_ID, userId)
            putString(KEY_CODE, code)
            putLong(KEY_SENT_AT_MILLIS, System.currentTimeMillis())
            putInt(KEY_RESEND_COUNT, 0)
        }
        return code
    }

    fun saveResend(code: String) {
        val nextCount = preferences.getInt(KEY_RESEND_COUNT, 0) + 1
        preferences.edit {
            putString(KEY_CODE, code)
            putLong(KEY_SENT_AT_MILLIS, System.currentTimeMillis())
            putInt(KEY_RESEND_COUNT, nextCount)
        }
    }

    fun hasActiveState(): Boolean {
        return getUserId() != -1L && !getCode().isNullOrEmpty()
    }

    fun getUserId(): Long {
        return preferences.getLong(KEY_USER_ID, -1L)
    }

    fun getCode(): String? {
        return preferences.getString(KEY_CODE, null)
    }

    fun isExpired(): Boolean {
        return getRemainingExpiryMillis() == 0L
    }

    fun canResend(): Boolean {
        return preferences.getInt(KEY_RESEND_COUNT, 0) < MAX_RESENDS
    }

    fun getRemainingCooldownMillis(): Long {
        return (COOLDOWN_MILLIS - getElapsedMillis()).coerceAtLeast(0L)
    }

    fun getRemainingExpiryMillis(): Long {
        return (EXPIRY_MILLIS - getElapsedMillis()).coerceAtLeast(0L)
    }

    fun clear() {
        preferences.edit { clear() }
    }

    fun generateCode(): String {
        val codeNumber = random.nextInt(CODE_UPPER_BOUND)
        return String.format(Locale.ROOT, "%06d", codeNumber)
    }

    private fun getElapsedMillis(): Long {
        val sentAtMillis = preferences.getLong(KEY_SENT_AT_MILLIS, 0L)
        return System.currentTimeMillis() - sentAtMillis
    }
}
