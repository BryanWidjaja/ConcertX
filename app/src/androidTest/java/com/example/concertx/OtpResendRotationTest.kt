package com.example.concertx

import android.Manifest
import android.content.Context
import android.view.View
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.prefs.OtpManager
import com.example.concertx.ui.auth.OtpActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val TEST_USERNAME = "resend_tester"
private const val PREF_NAME = "otp_state"
private const val KEY_LAST_SENT_AT = "lastSentAtMillis"
private const val ONE_SECOND_MS = 1_000L
private const val RESEND_TIMEOUT_MS = 15_000L
private const val ENABLE_TIMEOUT_MS = 3_000L
private const val POLL_INTERVAL_MS = 100L

@RunWith(AndroidJUnit4::class)
class OtpResendRotationTest {

    private lateinit var context: Context
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var otpManager: OtpManager
    private lateinit var scenario: ActivityScenario<OtpActivity>

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbHelper = DatabaseHelper.getInstance(context)
        otpManager = OtpManager(context)
        removeTestUser()
        val userId = UserDao(dbHelper).insert(
            TEST_USERNAME,
            "hash",
            "resend@example.com",
            "08123456789",
        )
        otpManager.issue(userId)
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.SEND_SMS,
        )
    }

    @After
    fun tearDown() {
        scenario.close()
        otpManager.clear()
        removeTestUser()
    }

    @Test
    fun resend_screenRecreatedDuringSend_commitsNewCode() {
        val firstCode = otpManager.getCode()
        allowResend()
        scenario = ActivityScenario.launch(OtpActivity::class.java)
        waitForResendEnabled()

        onView(withId(R.id.tv_resend_text)).perform(click())
        scenario.recreate()
        waitForResendCommit()

        assertEquals(1, otpManager.getResendCount())
        assertNotEquals(firstCode, otpManager.getCode())
    }

    private fun allowResend() {
        val cooldownWithMarginMs = OtpManager.COOLDOWN_DURATION_MS + ONE_SECOND_MS
        val pastMillis = System.currentTimeMillis() - cooldownWithMarginMs
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putLong(KEY_LAST_SENT_AT, pastMillis)
        }
    }

    private fun waitForResendEnabled() {
        val deadline = System.currentTimeMillis() + ENABLE_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline && !isResendEnabled()) {
            Thread.sleep(POLL_INTERVAL_MS)
        }
    }

    private fun isResendEnabled(): Boolean {
        var isEnabled = false
        scenario.onActivity { activity ->
            isEnabled = activity.findViewById<View>(R.id.tv_resend_text).isEnabled
        }
        return isEnabled
    }

    private fun waitForResendCommit() {
        val deadline = System.currentTimeMillis() + RESEND_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline && otpManager.getResendCount() == 0) {
            Thread.sleep(POLL_INTERVAL_MS)
        }
    }

    private fun removeTestUser() {
        dbHelper.writableDatabase.delete("Users", "Username = ?", arrayOf(TEST_USERNAME))
    }
}
