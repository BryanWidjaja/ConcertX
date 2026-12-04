package com.example.concertx.data.local.prefs

import android.content.Context
import android.content.SharedPreferences
import java.security.SecureRandom

class OtpManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val random = SecureRandom()

    companion object {
        private const val PREF_NAME = "otp_state"
        private const val KEY_USER_ID = "userId"
        private const val KEY_CODE = "code"
        private const val KEY_SENT_AT = "sentAtMillis"
        private const val KEY_RESEND_COUNT = "resendCount"
        private const val KEY_LAST_SENT_AT = "lastSentAtMillis"

        const val EXPIRY_DURATION_MS = 180_000L // 3 minutes
        const val COOLDOWN_DURATION_MS = 30_000L // 30 seconds
        const val MAX_RESENDS = 3
    }

    fun issue(userId: Long): String {
        val code = generateCode()
        val now = System.currentTimeMillis()
        prefs.edit()
            .putLong(KEY_USER_ID, userId)
            .putString(KEY_CODE, code)
            .putLong(KEY_SENT_AT, now)
            .putLong(KEY_LAST_SENT_AT, now)
            .putInt(KEY_RESEND_COUNT, 0)
            .apply()
        return code
    }

    fun resend(userId: Long): String? {
        val count = getResendCount()
        if (count >= MAX_RESENDS) {
            return null
        }
        val code = generateCode()
        val now = System.currentTimeMillis()
        prefs.edit()
            .putLong(KEY_USER_ID, userId)
            .putString(KEY_CODE, code)
            .putLong(KEY_SENT_AT, now)
            .putLong(KEY_LAST_SENT_AT, now)
            .putInt(KEY_RESEND_COUNT, count + 1)
            .apply()
        return code
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, -1L)
    fun getCode(): String? = prefs.getString(KEY_CODE, null)
    fun getSentAtMillis(): Long = prefs.getLong(KEY_SENT_AT, 0L)
    fun getLastSentAtMillis(): Long = prefs.getLong(KEY_LAST_SENT_AT, 0L)
    fun getResendCount(): Int = prefs.getInt(KEY_RESEND_COUNT, 0)

    fun hasActiveState(): Boolean {
        return getUserId() != -1L && !getCode().isNullOrEmpty()
    }

    fun isExpired(): Boolean {
        val sentAt = getSentAtMillis()
        if (sentAt <= 0L) return true
        return (System.currentTimeMillis() - sentAt) > EXPIRY_DURATION_MS
    }

    fun isCooldown(): Boolean {
        val lastSent = getLastSentAtMillis()
        if (lastSent <= 0L) return false
        return (System.currentTimeMillis() - lastSent) < COOLDOWN_DURATION_MS
    }

    fun remainingCooldownSeconds(): Int {
        val lastSent = getLastSentAtMillis()
        val elapsed = System.currentTimeMillis() - lastSent
        val rem = (COOLDOWN_DURATION_MS - elapsed) / 1000
        return if (rem > 0) rem.toInt() else 0
    }

    fun remainingExpirySeconds(): Int {
        val sentAt = getSentAtMillis()
        val elapsed = System.currentTimeMillis() - sentAt
        val rem = (EXPIRY_DURATION_MS - elapsed) / 1000
        return if (rem > 0) rem.toInt() else 0
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun generateCode(): String {
        val number = random.nextInt(1_000_000)
        return String.format("%06d", number)
    }
}
