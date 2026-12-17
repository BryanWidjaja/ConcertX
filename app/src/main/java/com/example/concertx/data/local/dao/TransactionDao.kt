package com.example.concertx.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log

import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.model.TransactionItem

private const val TAG = "TransactionDao"

class TransactionDao(private val dbHelper: DatabaseHelper) {

    fun purchase(userId: Long, concertId: Int, quantity: Int): Boolean {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val isPurchased = recordPurchase(db, userId, concertId, quantity)
            if (isPurchased) {
                db.setTransactionSuccessful()
            }
            return isPurchased
        } catch (error: SQLException) {
            Log.e(TAG, "Failed to purchase tickets for concert $concertId", error)
            return false
        } finally {
            db.endTransaction()
        }
    }

    fun getForUser(userId: Long): List<TransactionItem> {
        val cursor = dbHelper.readableDatabase.rawQuery(
            """
            SELECT t.TransactionID, t.Quantity, c.Title, c.Venue, c.City, c.Date, c.Image
            FROM Transactions t
            JOIN Concerts c ON c.ConcertID = t.ConcertID
            WHERE t.UserID = ?
            ORDER BY t.TransactionID DESC
            """,
            arrayOf(userId.toString()),
        )
        return cursor.use { rows ->
            val items = mutableListOf<TransactionItem>()
            while (rows.moveToNext()) {
                items.add(parseTransactionItem(rows))
            }
            items
        }
    }

    fun updateQuantity(transactionId: Long, newQuantity: Int): Boolean {
        val values = ContentValues().apply {
            put("Quantity", newQuantity)
        }
        val updatedRows = dbHelper.writableDatabase.update(
            "Transactions",
            values,
            "TransactionID = ?",
            arrayOf(transactionId.toString()),
        )
        return updatedRows > 0
    }

    fun delete(transactionId: Long): Boolean {
        val deletedRows = dbHelper.writableDatabase.delete(
            "Transactions",
            "TransactionID = ?",
            arrayOf(transactionId.toString()),
        )
        return deletedRows > 0
    }

    private fun recordPurchase(
        db: SQLiteDatabase,
        userId: Long,
        concertId: Int,
        quantity: Int,
    ): Boolean {
        val currentStock = readConcertStock(db, concertId)
        if (quantity <= 0 || quantity > currentStock) {
            return false
        }

        val values = ContentValues().apply {
            put("UserID", userId)
            put("ConcertID", concertId)
            put("Quantity", quantity)
        }
        if (db.insert("Transactions", null, values) == -1L) {
            return false
        }

        db.execSQL(
            "UPDATE Concerts SET Stock = Stock - ? WHERE ConcertID = ?",
            arrayOf<Any>(quantity, concertId),
        )
        return true
    }

    private fun readConcertStock(db: SQLiteDatabase, concertId: Int): Int {
        val cursor = db.rawQuery(
            "SELECT Stock FROM Concerts WHERE ConcertID = ?",
            arrayOf(concertId.toString()),
        )
        return cursor.use { rows ->
            if (rows.moveToFirst()) rows.getInt(0) else -1
        }
    }

    private fun parseTransactionItem(cursor: Cursor): TransactionItem {
        return TransactionItem(
            transactionId = cursor.getLong(cursor.getColumnIndexOrThrow("TransactionID")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("Title")),
            venue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")),
            city = cursor.getString(cursor.getColumnIndexOrThrow("City")),
            date = cursor.getString(cursor.getColumnIndexOrThrow("Date")),
            image = cursor.getString(cursor.getColumnIndexOrThrow("Image")),
            quantity = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity")),
        )
    }
}
