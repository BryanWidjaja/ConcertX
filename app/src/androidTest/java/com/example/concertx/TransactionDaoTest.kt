package com.example.concertx

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.data.local.dao.TransactionDao
import com.example.concertx.data.local.dao.UserDao
import com.example.concertx.data.model.Concert
import com.example.concertx.data.model.PurchaseResult
import com.example.concertx.data.model.UpdateResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val CONCERT_ID = 1
private const val INITIAL_STOCK = 10

@RunWith(AndroidJUnit4::class)
class TransactionDaoTest {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var concertDao: ConcertDao
    private lateinit var transactionDao: TransactionDao
    private var userId = 0L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        dbHelper = DatabaseHelper(context, databaseName = null)
        concertDao = ConcertDao(dbHelper)
        transactionDao = TransactionDao(dbHelper)
        userId = UserDao(dbHelper).insert("tester", "hash", "tester@example.com", "08123456789")
        concertDao.upsertAll(listOf(createConcert()))
    }

    @After
    fun tearDown() {
        dbHelper.close()
    }

    @Test
    fun purchase_withinStock_lowersStock() {
        val result = transactionDao.purchase(userId, CONCERT_ID, 3)

        assertEquals(PurchaseResult.Success, result)
        assertEquals(INITIAL_STOCK - 3, readStock())
    }

    @Test
    fun purchase_aboveStock_failsAndKeepsStock() {
        val result = transactionDao.purchase(userId, CONCERT_ID, INITIAL_STOCK + 1)

        assertEquals(PurchaseResult.OutOfStock(INITIAL_STOCK), result)
        assertEquals(INITIAL_STOCK, readStock())
        assertTrue(transactionDao.getForUser(userId).isEmpty())
    }

    @Test
    fun updateQuantity_toLarger_lowersStockByDelta() {
        transactionDao.purchase(userId, CONCERT_ID, 2)
        val transactionId = transactionDao.getForUser(userId).first().transactionId

        val result = transactionDao.updateQuantity(transactionId, 5)

        assertEquals(UpdateResult.Success, result)
        assertEquals(INITIAL_STOCK - 5, readStock())
    }

    @Test
    fun updateQuantity_toSmaller_raisesStockByDelta() {
        transactionDao.purchase(userId, CONCERT_ID, 5)
        val transactionId = transactionDao.getForUser(userId).first().transactionId

        val result = transactionDao.updateQuantity(transactionId, 2)

        assertEquals(UpdateResult.Success, result)
        assertEquals(INITIAL_STOCK - 2, readStock())
    }

    @Test
    fun delete_existingTransaction_restoresStock() {
        transactionDao.purchase(userId, CONCERT_ID, 4)
        val transactionId = transactionDao.getForUser(userId).first().transactionId

        val isDeleted = transactionDao.delete(transactionId)

        assertTrue(isDeleted)
        assertEquals(INITIAL_STOCK, readStock())
        assertTrue(transactionDao.getForUser(userId).isEmpty())
    }

    private fun readStock(): Int {
        return concertDao.getById(CONCERT_ID)?.stock ?: -1
    }

    private fun createConcert(): Concert {
        return Concert(
            concertId = CONCERT_ID,
            title = "Test Concert",
            artist = "Test Artist",
            venue = "Test Venue",
            city = "Jakarta",
            latitude = -6.2,
            longitude = 106.8,
            date = "2030-01-01",
            price = 100000,
            stock = INITIAL_STOCK,
            image = "https://example.com/image.jpg",
            description = "Test description",
        )
    }
}
