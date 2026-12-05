package com.example.concertx.data.remote

import com.example.concertx.data.model.Concert
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConcertRangesTest {

    @Test
    fun validConcertIsStorable() {
        val isStorable = hasStorableRanges(createConcert())

        assertTrue(isStorable)
    }

    @Test
    fun latitudeAboveNinetyIsRejected() {
        val isStorable = hasStorableRanges(createConcert(latitude = 90.5))

        assertFalse(isStorable)
    }

    @Test
    fun longitudeBelowMinusOneEightyIsRejected() {
        val isStorable = hasStorableRanges(createConcert(longitude = -180.5))

        assertFalse(isStorable)
    }

    @Test
    fun boundaryCoordinatesAreStorable() {
        val isStorable = hasStorableRanges(createConcert(latitude = 90.0, longitude = -180.0))

        assertTrue(isStorable)
    }

    @Test
    fun negativePriceIsRejected() {
        val isStorable = hasStorableRanges(createConcert(price = -1))

        assertFalse(isStorable)
    }

    @Test
    fun negativeStockIsRejected() {
        val isStorable = hasStorableRanges(createConcert(stock = -1))

        assertFalse(isStorable)
    }

    @Test
    fun zeroStockIsStorable() {
        val isStorable = hasStorableRanges(createConcert(stock = 0))

        assertTrue(isStorable)
    }

    private fun createConcert(
        latitude: Double = -6.2,
        longitude: Double = 106.8,
        price: Int = 100000,
        stock: Int = 10,
    ): Concert {
        return Concert(
            concertId = 1,
            title = "Test Concert",
            artist = "Test Artist",
            venue = "Test Venue",
            city = "Jakarta",
            latitude = latitude,
            longitude = longitude,
            date = "2030-01-01",
            price = price,
            stock = stock,
            image = "lany",
            description = "Test description",
        )
    }
}
