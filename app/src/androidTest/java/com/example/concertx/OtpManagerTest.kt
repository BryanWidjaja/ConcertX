package com.example.concertx

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.concertx.data.local.prefs.OtpManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val PREF_NAME = "otp_state"
private const val KEY_SENT_AT = "sentAtMillis"
private const val KEY_LAST_SENT_AT = "lastSentAtMillis"
private const val USER_ID = 7L
private const val ONE_SECOND_MS = 1_000L
private const val CODE_LENGTH = 6

@RunWith(AndroidJUnit4::class)
class OtpManagerTest {

    private lateinit var context: Context
    private lateinit var otpManager: OtpManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        otpManager = OtpManager(context)
        otpManager.clear()
    }

    @After
    fun tearDown() {
        otpManager.clear()
    }

    @Test
    fun issue_newCode_isSixDigitsAndStored() {
        val code = otpManager.issue(USER_ID)

        assertEquals(CODE_LENGTH, code.length)
        assertTrue(code.all { character -> character.isDigit() })
        assertEquals(code, otpManager.getCode())
        assertEquals(USER_ID, otpManager.getUserId())
        assertTrue(otpManager.hasActiveState())
    }

    @Test
    fun isExpired_freshCode_returnsFalse() {
        otpManager.issue(USER_ID)

        assertFalse(otpManager.isExpired())
    }

    @Test
    fun isExpired_codeOlderThanThreeMinutes_returnsTrue() {
        otpManager.issue(USER_ID)
        backdate(KEY_SENT_AT, OtpManager.EXPIRY_DURATION_MS + ONE_SECOND_MS)

        assertTrue(otpManager.isExpired())
    }

    @Test
    fun remainingCooldownSeconds_justIssued_isAboutThirty() {
        otpManager.issue(USER_ID)

        val seconds = otpManager.remainingCooldownSeconds()

        assertTrue(seconds in 29..30)
    }

    @Test
    fun remainingCooldownSeconds_afterThirtySeconds_isZero() {
        otpManager.issue(USER_ID)
        backdate(KEY_LAST_SENT_AT, OtpManager.COOLDOWN_DURATION_MS + ONE_SECOND_MS)

        assertEquals(0, otpManager.remainingCooldownSeconds())
    }

    @Test
    fun hasAttemptsLeft_afterFiveWrongAttempts_returnsFalse() {
        otpManager.issue(USER_ID)

        repeat(OtpManager.MAX_VERIFY_ATTEMPTS) {
            otpManager.recordWrongAttempt()
        }

        assertFalse(otpManager.hasAttemptsLeft())
    }

    @Test
    fun hasAttemptsLeft_afterFourWrongAttempts_returnsTrue() {
        otpManager.issue(USER_ID)

        repeat(OtpManager.MAX_VERIFY_ATTEMPTS - 1) {
            otpManager.recordWrongAttempt()
        }

        assertTrue(otpManager.hasAttemptsLeft())
    }

    @Test
    fun hasResendsLeft_afterThreeResends_returnsFalse() {
        otpManager.issue(USER_ID)

        repeat(OtpManager.MAX_RESENDS) {
            otpManager.commitResend(otpManager.generateCode())
        }

        assertFalse(otpManager.hasResendsLeft())
    }

    @Test
    fun commitResend_afterWrongAttempts_resetsAttempts() {
        otpManager.issue(USER_ID)
        repeat(OtpManager.MAX_VERIFY_ATTEMPTS) {
            otpManager.recordWrongAttempt()
        }
        val newCode = otpManager.generateCode()

        otpManager.commitResend(newCode)

        assertTrue(otpManager.hasAttemptsLeft())
        assertEquals(newCode, otpManager.getCode())
    }

    @Test
    fun clear_issuedCode_removesActiveState() {
        otpManager.issue(USER_ID)

        otpManager.clear()

        assertFalse(otpManager.hasActiveState())
    }

    private fun backdate(key: String, ageMillis: Long) {
        val backdatedMillis = System.currentTimeMillis() - ageMillis
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putLong(key, backdatedMillis)
        }
    }
}
