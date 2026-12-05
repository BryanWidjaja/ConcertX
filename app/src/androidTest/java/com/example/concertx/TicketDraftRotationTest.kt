package com.example.concertx

import android.content.Context
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.data.local.dao.TransactionDao
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.data.model.Concert
import com.example.concertx.ui.home.HomeActivity
import org.hamcrest.Matchers.allOf
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val TEST_CONCERT_ID = 9001
private const val TEST_USERNAME = "rotation_tester"
private const val SAVED_QUANTITY = 2
private const val DRAFT_TEXT = "5"
private const val ROW_TIMEOUT_MS = 10_000L
private const val POLL_INTERVAL_MS = 100L

@RunWith(AndroidJUnit4::class)
class TicketDraftRotationTest {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var scenario: ActivityScenario<HomeActivity>
    private var userId = 0L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        dbHelper = DatabaseHelper.getInstance(context)
        sessionManager = SessionManager(context)
        removeTestRows()
        userId = UserDao(dbHelper).insert(
            TEST_USERNAME,
            "hash",
            "rotation@example.com",
            "08123456789",
        )
        ConcertDao(dbHelper).upsertAll(listOf(createConcert()))
        TransactionDao(dbHelper).purchase(userId, TEST_CONCERT_ID, SAVED_QUANTITY)
        sessionManager.start(userId)
    }

    @After
    fun tearDown() {
        scenario.close()
        sessionManager.clear()
        removeTestRows()
    }

    @Test
    fun ticketDraft_afterRotation_keepsTextAndEnabledUpdate() {
        scenario = ActivityScenario.launch(HomeActivity::class.java)
        onView(withId(R.id.nav_tickets)).perform(click())
        waitForTicketRow()
        onView(allOf(withId(R.id.et_quantity), isDisplayed())).perform(replaceText(DRAFT_TEXT))

        scenario.recreate()
        waitForTicketRow()

        onView(allOf(withId(R.id.et_quantity), isDisplayed())).check(matches(withText(DRAFT_TEXT)))
        onView(allOf(withId(R.id.btn_update_quantity), isDisplayed())).check(matches(isEnabled()))
    }

    private fun removeTestRows() {
        val db = dbHelper.writableDatabase
        val concertArgs = arrayOf(TEST_CONCERT_ID.toString())
        db.delete("Transactions", "ConcertID = ?", concertArgs)
        db.delete("Concerts", "ConcertID = ?", concertArgs)
        db.delete("Users", "Username = ?", arrayOf(TEST_USERNAME))
    }

    private fun waitForTicketRow() {
        val deadline = System.currentTimeMillis() + ROW_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            if (isTicketRowShown()) {
                return
            }
            Thread.sleep(POLL_INTERVAL_MS)
        }
        throw AssertionError("Expected a ticket row within $ROW_TIMEOUT_MS ms, found none")
    }

    private fun isTicketRowShown(): Boolean {
        var rowCount = 0
        scenario.onActivity { activity ->
            val ticketList = activity.findViewById<RecyclerView>(R.id.rv_transactions)
            rowCount = ticketList?.childCount ?: 0
        }
        return rowCount > 0
    }

    private fun createConcert(): Concert {
        return Concert(
            concertId = TEST_CONCERT_ID,
            title = "Rotation Test Concert",
            artist = "Test Artist",
            venue = "Test Venue",
            city = "Jakarta",
            latitude = -6.2,
            longitude = 106.8,
            date = "2030-01-01",
            price = 100000,
            stock = 10,
            image = "lany",
            description = "Test description",
        )
    }
}
