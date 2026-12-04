package com.example.concertx.data.local.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.security.SecureRandom
import java.util.Locale

class OtpManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREF_NAME,
        Context.MODE_PRIVATE,
    )
    private val random = SecureRandom()

    companion object {
        private const val PREF_NAME = "otp_state"
        private const val KEY_USER_ID = "userId"
        private const val KEY_CODE = "code"
        private const val KEY_SENT_AT = "sentAtMillis"
        private const val KEY_RESEND_COUNT = "resendCount"
        private const val KEY_LAST_SENT_AT = "lastSentAtMillis"
        private const val KEY_VERIFY_ATTEMPTS = "verifyAttempts"
        private const val MILLIS_PER_SECOND = 1000
        private const val CODE_UPPER_BOUND = 1_000_000

        const val EXPIRY_DURATION_MS = 180_000L
        const val COOLDOWN_DURATION_MS = 30_000L
        const val MAX_RESENDS = 3
        const val MAX_VERIFY_ATTEMPTS = 5
    }

    fun issue(userId: Long): String {
        val code = generateCode()
        val now = System.currentTimeMillis()
        prefs.edit {
            putLong(KEY_USER_ID, userId)
            putString(KEY_CODE, code)
            putLong(KEY_SENT_AT, now)
            putLong(KEY_LAST_SENT_AT, now)
            putInt(KEY_RESEND_COUNT, 0)
            putInt(KEY_VERIFY_ATTEMPTS, 0)
        }
        return code
    }

    fun commitResend(code: String) {
        val now = System.currentTimeMillis()
        prefs.edit {
            putString(KEY_CODE, code)
            putLong(KEY_SENT_AT, now)
            putLong(KEY_LAST_SENT_AT, now)
            putInt(KEY_RESEND_COUNT, getResendCount() + 1)
            putInt(KEY_VERIFY_ATTEMPTS, 0)
        }
    }

    fun recordWrongAttempt() {
        prefs.edit { putInt(KEY_VERIFY_ATTEMPTS, getVerifyAttempts() + 1) }
    }

    fun hasAttemptsLeft(): Boolean = getVerifyAttempts() < MAX_VERIFY_ATTEMPTS

    fun hasResendsLeft(): Boolean = getResendCount() < MAX_RESENDS

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, -1L)

    fun getCode(): String? = prefs.getString(KEY_CODE, null)

    fun getSentAtMillis(): Long = prefs.getLong(KEY_SENT_AT, 0L)

    fun getLastSentAtMillis(): Long = prefs.getLong(KEY_LAST_SENT_AT, 0L)

    fun getResendCount(): Int = prefs.getInt(KEY_RESEND_COUNT, 0)

    private fun getVerifyAttempts(): Int = prefs.getInt(KEY_VERIFY_ATTEMPTS, 0)

    fun hasActiveState(): Boolean {
        return getUserId() != -1L && !getCode().isNullOrEmpty()
    }

    fun isExpired(): Boolean {
        val sentAt = getSentAtMillis()
        if (sentAt <= 0L) {
            return true
        }
        return (System.currentTimeMillis() - sentAt) > EXPIRY_DURATION_MS
    }

    fun remainingCooldownSeconds(): Int {
        val lastSent = getLastSentAtMillis()
        val elapsed = System.currentTimeMillis() - lastSent
        return ceilSeconds(COOLDOWN_DURATION_MS - elapsed)
    }

    fun remainingExpirySeconds(): Int {
        val sentAt = getSentAtMillis()
        val elapsed = System.currentTimeMillis() - sentAt
        return ceilSeconds(EXPIRY_DURATION_MS - elapsed)
    }

    private fun ceilSeconds(remainingMillis: Long): Int {
        if (remainingMillis <= 0L) {
            return 0
        }
        return ((remainingMillis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt()
    }

    fun clear() {
        prefs.edit { clear() }
    }

    fun generateCode(): String {
        val number = random.nextInt(CODE_UPPER_BOUND)
        return String.format(Locale.ROOT, "%06d", number)
    }
}
