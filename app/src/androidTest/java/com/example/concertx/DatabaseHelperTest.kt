package com.example.concertx

import android.content.ContentValues
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.UserDao
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val UNKNOWN_CONCERT_ID = 999
private const val OUT_OF_RANGE_LATITUDE = 91.0
private const val NEGATIVE_STOCK = -1
private const val VALID_CONCERT_ID = 1
private const val VALID_LATITUDE = -6.2
private const val VALID_STOCK = 10
private const val FOREIGN_KEYS_ENABLED = 1
private const val REJECTED_ROW_ID = -1L

@RunWith(AndroidJUnit4::class)
class DatabaseHelperTest {

    private lateinit var dbHelper: DatabaseHelper

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        dbHelper = DatabaseHelper(context, databaseName = null)
    }

    @After
    fun tearDown() {
        dbHelper.close()
    }

    @Test
    fun foreignKeys_areEnabled() {
        val foreignKeysValue = dbHelper.writableDatabase
            .rawQuery("PRAGMA foreign_keys", null)
            .use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }

        assertEquals(FOREIGN_KEYS_ENABLED, foreignKeysValue)
    }

    @Test
    fun insertTransaction_unknownConcert_isRejected() {
        val userId = UserDao(dbHelper).insert("tester", "hash", "tester@example.com", "08123456789")
        val values = ContentValues().apply {
            put("UserID", userId)
            put("ConcertID", UNKNOWN_CONCERT_ID)
            put("Quantity", 1)
        }

        val rowId = dbHelper.writableDatabase.insert("Transactions", null, values)

        assertEquals(REJECTED_ROW_ID, rowId)
    }

    @Test
    fun insertConcert_latitudeOutOfRange_isRejected() {
        val values = concertValues(latitude = OUT_OF_RANGE_LATITUDE)

        val rowId = dbHelper.writableDatabase.insert("Concerts", null, values)

        assertEquals(REJECTED_ROW_ID, rowId)
    }

    @Test
    fun insertConcert_negativeStock_isRejected() {
        val values = concertValues(stock = NEGATIVE_STOCK)

        val rowId = dbHelper.writableDatabase.insert("Concerts", null, values)

        assertEquals(REJECTED_ROW_ID, rowId)
    }

    private fun concertValues(
        latitude: Double = VALID_LATITUDE,
        stock: Int = VALID_STOCK,
    ): ContentValues {
        return ContentValues().apply {
            put("ConcertID", VALID_CONCERT_ID)
            put("Title", "Test Concert")
            put("Artist", "Test Artist")
            put("Venue", "Test Venue")
            put("City", "Jakarta")
            put("Latitude", latitude)
            put("Longitude", 106.8)
            put("Date", "2030-01-01")
            put("Price", 100000)
            put("Stock", stock)
            put("Image", "https://example.com/image.jpg")
            put("Description", "Test description")
        }
    }
}
