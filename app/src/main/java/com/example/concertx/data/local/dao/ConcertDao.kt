package com.example.concertx.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.core.database.sqlite.transaction

import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.model.Concert

private val LIKE_WILDCARD_REGEX = Regex("""[\\%_]""")

class ConcertDao(private val dbHelper: DatabaseHelper) {

    fun upsertAll(concerts: List<Concert>) {
        dbHelper.writableDatabase.transaction {
            for (concert in concerts) {
                upsertConcert(this, concert)
            }
        }
    }

    fun getAll(): List<Concert> {
        val cursor = dbHelper.readableDatabase.rawQuery(
            "SELECT * FROM Concerts ORDER BY Date ASC, ConcertID ASC",
            null,
        )
        return cursor.use { parseConcerts(it) }
    }

    fun getById(concertId: Int): Concert? {
        val cursor = dbHelper.readableDatabase.rawQuery(
            "SELECT * FROM Concerts WHERE ConcertID = ?",
            arrayOf(concertId.toString()),
        )
        return cursor.use { rows ->
            if (rows.moveToFirst()) parseConcert(rows) else null
        }
    }

    fun search(query: String): List<Concert> {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            return getAll()
        }

        val escapedQuery = trimmedQuery.replace(LIKE_WILDCARD_REGEX) { match -> "\\${match.value}" }
        val pattern = "%$escapedQuery%"
        val cursor = dbHelper.readableDatabase.rawQuery(
            """
            SELECT * FROM Concerts
            WHERE Title LIKE ? ESCAPE '\'
                OR Artist LIKE ? ESCAPE '\'
                OR City LIKE ? ESCAPE '\'
            ORDER BY Date ASC, ConcertID ASC
            """,
            arrayOf(pattern, pattern, pattern),
        )
        return cursor.use { parseConcerts(it) }
    }

    private fun upsertConcert(db: SQLiteDatabase, concert: Concert) {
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
        val updatedRows = db.update(
            "Concerts",
            values,
            "ConcertID = ?",
            arrayOf(concert.concertId.toString()),
        )
        if (updatedRows == 0) {
            values.put("ConcertID", concert.concertId)
            values.put("Stock", concert.stock)
            db.insert("Concerts", null, values)
        }
    }

    private fun parseConcerts(cursor: Cursor): List<Concert> {
        val concerts = mutableListOf<Concert>()
        while (cursor.moveToNext()) {
            concerts.add(parseConcert(cursor))
        }
        return concerts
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
            description = cursor.getString(cursor.getColumnIndexOrThrow("Description")),
        )
    }
}
