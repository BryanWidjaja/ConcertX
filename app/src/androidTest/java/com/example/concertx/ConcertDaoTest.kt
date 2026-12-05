package com.example.concertx

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.data.model.Concert
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val CONCERT_ID = 1
private const val INITIAL_STOCK = 10
private const val UPDATED_PRICE = 150000

@RunWith(AndroidJUnit4::class)
class ConcertDaoTest {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var concertDao: ConcertDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        dbHelper = DatabaseHelper(context, databaseName = null)
        concertDao = ConcertDao(dbHelper)
    }

    @After
    fun tearDown() {
        dbHelper.close()
    }

    @Test
    fun upsertAll_newConcert_insertsIt() {
        concertDao.upsertAll(listOf(createConcert()))

        assertEquals(createConcert(), concertDao.getById(CONCERT_ID))
    }

    @Test
    fun upsertAll_existingConcert_keepsLocalStock() {
        concertDao.upsertAll(listOf(createConcert()))

        concertDao.upsertAll(listOf(createConcert(stock = 99, price = UPDATED_PRICE)))

        val saved = concertDao.getById(CONCERT_ID)
        assertEquals(INITIAL_STOCK, saved?.stock)
        assertEquals(UPDATED_PRICE, saved?.price)
    }

    @Test
    fun search_percentSign_matchesLiterally() {
        concertDao.upsertAll(
            listOf(
                createConcert(concertId = 1, title = "100% Live"),
                createConcert(concertId = 2, title = "Live Night"),
            ),
        )

        val results = concertDao.search("100%")

        assertEquals(listOf(1), results.map { concert -> concert.concertId })
    }

    @Test
    fun search_underscore_doesNotMatchAnyCharacter() {
        concertDao.upsertAll(
            listOf(
                createConcert(concertId = 1, title = "A_B"),
                createConcert(concertId = 2, title = "AXB"),
            ),
        )

        val results = concertDao.search("A_B")

        assertEquals(listOf(1), results.map { concert -> concert.concertId })
    }

    @Test
    fun search_blankQuery_returnsAll() {
        concertDao.upsertAll(
            listOf(
                createConcert(concertId = 1),
                createConcert(concertId = 2),
            ),
        )

        val results = concertDao.search("   ")

        assertEquals(2, results.size)
    }

    private fun createConcert(
        concertId: Int = CONCERT_ID,
        title: String = "Test Concert",
        stock: Int = INITIAL_STOCK,
        price: Int = 100000,
    ): Concert {
        return Concert(
            concertId = concertId,
            title = title,
            artist = "Test Artist",
            venue = "Test Venue",
            city = "Jakarta",
            latitude = -6.2,
            longitude = 106.8,
            date = "2030-01-01",
            price = price,
            stock = stock,
            image = "https://example.com/image.jpg",
            description = "Test description",
        )
    }
}
