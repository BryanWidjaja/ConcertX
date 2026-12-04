package com.example.concertx.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.model.Concert

class ConcertDao(private val dbHelper: DatabaseHelper) {

    fun upsertAll(list: List<Concert>) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            for (concert in list) {
                val existsCursor = db.rawQuery(
                    "SELECT 1 FROM Concerts WHERE ConcertID = ?",
                    arrayOf(concert.concertId.toString())
                )
                val exists = existsCursor.use { it.moveToFirst() }

                if (exists) {
                    // Update all fields except Stock
                    val values = ContentValues().apply {
                        put("Title", concert.title)
                        put("Artist", concert.artist)
                        put("Venue", concert.venue)
                        put("City", concert.city)
                        put("Latitude", concert.latitude)
                        put("Longitude", concert.longitude)
                        put("Date", concert.date)
                        put("Price", concert.price)
                        put("Image", concert.image)
                        put("Description", concert.description)
                    }
                    db.update(
                        "Concerts",
                        values,
                        "ConcertID = ?",
                        arrayOf(concert.concertId.toString())
                    )
                } else {
                    // Insert all fields including Stock
                    val values = ContentValues().apply {
                        put("ConcertID", concert.concertId)
                        put("Title", concert.title)
                        put("Artist", concert.artist)
                        put("Venue", concert.venue)
                        put("City", concert.city)
                        put("Latitude", concert.latitude)
                        put("Longitude", concert.longitude)
                        put("Date", concert.date)
                        put("Price", concert.price)
                        put("Stock", concert.stock)
                        put("Image", concert.image)
                        put("Description", concert.description)
                    }
                    db.insert("Concerts", null, values)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAll(): List<Concert> {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM Concerts ORDER BY Date ASC, ConcertID ASC",
            null
        )
        return cursor.use { extractConcerts(it) }
    }

    fun getById(id: Int): Concert? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM Concerts WHERE ConcertID = ?",
            arrayOf(id.toString())
        )
        return cursor.use {
            if (it.moveToFirst()) {
                parseConcert(it)
            } else {
                null
            }
        }
    }

    fun search(query: String): List<Concert> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return getAll()
        }

        val escaped = trimmed
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        val pattern = "%$escaped%"

        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            """
            SELECT * FROM Concerts 
            WHERE Title LIKE ? ESCAPE '\' 
               OR Artist LIKE ? ESCAPE '\' 
               OR City LIKE ? ESCAPE '\' 
            ORDER BY Date ASC, ConcertID ASC
            """.trimIndent(),
            arrayOf(pattern, pattern, pattern)
        )
        return cursor.use { extractConcerts(it) }
    }

    private fun extractConcerts(cursor: Cursor): List<Concert> {
        val list = mutableListOf<Concert>()
        while (cursor.moveToNext()) {
            list.add(parseConcert(cursor))
        }
        return list
    }

    private fun parseConcert(cursor: Cursor): Concert {
        return Concert(
            concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("Title")),
            artist = cursor.getString(cursor.getColumnIndexOrThrow("Artist")),
            venue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")),
            city = cursor.getString(cursor.getColumnIndexOrThrow("City")),
            latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Latitude")),
            longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Longitude")),
            date = cursor.getString(cursor.getColumnIndexOrThrow("Date")),
            price = cursor.getInt(cursor.getColumnIndexOrThrow("Price")),
            stock = cursor.getInt(cursor.getColumnIndexOrThrow("Stock")),
            image = cursor.getString(cursor.getColumnIndexOrThrow("Image")),
            description = cursor.getString(cursor.getColumnIndexOrThrow("Description"))
        )
    }
}
