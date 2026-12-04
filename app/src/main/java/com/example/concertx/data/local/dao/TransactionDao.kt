package com.example.concertx.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.model.PurchaseResult
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.data.model.UpdateResult

private const val TAG = "TransactionDao"

private data class Booking(val concertId: Int, val quantity: Int)

private data class StockedBooking(val concertId: Int, val quantity: Int, val stock: Int)

class TransactionDao(private val dbHelper: DatabaseHelper) {

    fun purchase(userId: Long, concertId: Int, quantity: Int): PurchaseResult {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val result = recordPurchase(db, userId, concertId, quantity)
            if (result is PurchaseResult.Success) {
                db.setTransactionSuccessful()
            }
            return result
        } catch (error: SQLException) {
            Log.e(TAG, "Purchase failed for concert $concertId", error)
            return PurchaseResult.Error(error.message ?: "Database error")
        } finally {
            db.endTransaction()
        }
    }

    fun getForUser(userId: Long): List<TransactionItem> {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            """
            SELECT t.TransactionID, t.Quantity, c.ConcertID, c.Title, c.Venue, c.City,
                c.Date, c.Image, c.Stock
            FROM Transactions t
            JOIN Concerts c ON c.ConcertID = t.ConcertID
            WHERE t.UserID = ?
            ORDER BY t.TransactionID DESC
            """.trimIndent(),
            arrayOf(userId.toString()),
        )
        val items = mutableListOf<TransactionItem>()
        cursor.use { rows ->
            while (rows.moveToNext()) {
                items.add(parseTransactionItem(rows))
            }
        }
        return items
    }

    fun updateQuantity(transactionId: Long, newQuantity: Int): UpdateResult {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val result = applyQuantity(db, transactionId, newQuantity)
            if (result is UpdateResult.Success) {
                db.setTransactionSuccessful()
            }
            return result
        } catch (error: SQLException) {
            Log.e(TAG, "Quantity update failed for transaction $transactionId", error)
            return UpdateResult.Error(error.message ?: "Database update failed")
        } finally {
            db.endTransaction()
        }
    }

    fun delete(transactionId: Long): Boolean {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val isDeleted = removeTransaction(db, transactionId)
            if (isDeleted) {
                db.setTransactionSuccessful()
            }
            return isDeleted
        } catch (error: SQLException) {
            Log.e(TAG, "Delete failed for transaction $transactionId", error)
            return false
        } finally {
            db.endTransaction()
        }
    }

    private fun recordPurchase(
        db: SQLiteDatabase,
        userId: Long,
        concertId: Int,
        quantity: Int,
    ): PurchaseResult {
        val currentStock = readStock(db, concertId)
        if (currentStock < 0) {
            return PurchaseResult.Error("Concert not found")
        }
        if (quantity > currentStock) {
            return PurchaseResult.OutOfStock(currentStock)
        }

        val values = ContentValues().apply {
            put("UserID", userId)
            put("ConcertID", concertId)
            put("Quantity", quantity)
        }
        if (db.insert("Transactions", null, values) == -1L) {
            return PurchaseResult.Error("Failed to record transaction")
        }

        if (decrementStock(db, concertId, quantity) == 0) {
            return PurchaseResult.OutOfStock(currentStock)
        }
        return PurchaseResult.Success
    }

    private fun applyQuantity(
        db: SQLiteDatabase,
        transactionId: Long,
        newQuantity: Int,
    ): UpdateResult {
        val existing = findTransactionWithStock(db, transactionId)
            ?: return UpdateResult.Error("Transaction not found")

        val delta = newQuantity - existing.quantity
        if (delta == 0) {
            return UpdateResult.Success
        }
        if (delta > existing.stock) {
            return UpdateResult.TooMany(existing.stock + existing.quantity)
        }

        writeQuantity(db, transactionId, existing.concertId, newQuantity, delta)
        return UpdateResult.Success
    }

    private fun removeTransaction(db: SQLiteDatabase, transactionId: Long): Boolean {
        val cursor = db.rawQuery(
            "SELECT ConcertID, Quantity FROM Transactions WHERE TransactionID = ?",
            arrayOf(transactionId.toString()),
        )
        val booking = cursor.use { rows ->
            if (rows.moveToFirst()) {
                Booking(
                    concertId = rows.getInt(rows.getColumnIndexOrThrow("ConcertID")),
                    quantity = rows.getInt(rows.getColumnIndexOrThrow("Quantity")),
                )
            } else {
                null
            }
        }
        if (booking == null) {
            return false
        }

        db.execSQL(
            "UPDATE Concerts SET Stock = Stock + ? WHERE ConcertID = ?",
            arrayOf(booking.quantity.toString(), booking.concertId.toString()),
        )
        db.delete("Transactions", "TransactionID = ?", arrayOf(transactionId.toString()))
        return true
    }

    private fun readStock(db: SQLiteDatabase, concertId: Int): Int {
        val stockCursor = db.rawQuery(
            "SELECT Stock FROM Concerts WHERE ConcertID = ?",
            arrayOf(concertId.toString()),
        )
        return stockCursor.use { rows ->
            if (rows.moveToFirst()) rows.getInt(0) else -1
        }
    }

    private fun decrementStock(db: SQLiteDatabase, concertId: Int, quantity: Int): Int {
        val statement = db.compileStatement(
            "UPDATE Concerts SET Stock = Stock - ? WHERE ConcertID = ? AND Stock >= ?",
        )
        return statement.use { compiled ->
            compiled.bindLong(1, quantity.toLong())
            compiled.bindLong(2, concertId.toLong())
            compiled.bindLong(3, quantity.toLong())
            compiled.executeUpdateDelete()
        }
    }

    private fun findTransactionWithStock(
        db: SQLiteDatabase,
        transactionId: Long,
    ): StockedBooking? {
        val cursor = db.rawQuery(
            """
            SELECT t.Quantity, c.Stock, c.ConcertID
            FROM Transactions t
            JOIN Concerts c ON c.ConcertID = t.ConcertID
            WHERE t.TransactionID = ?
            """.trimIndent(),
            arrayOf(transactionId.toString()),
        )
        return cursor.use { rows ->
            if (rows.moveToFirst()) {
                StockedBooking(
                    concertId = rows.getInt(rows.getColumnIndexOrThrow("ConcertID")),
                    quantity = rows.getInt(rows.getColumnIndexOrThrow("Quantity")),
                    stock = rows.getInt(rows.getColumnIndexOrThrow("Stock")),
                )
            } else {
                null
            }
        }
    }

    private fun writeQuantity(
        db: SQLiteDatabase,
        transactionId: Long,
        concertId: Int,
        newQuantity: Int,
        delta: Int,
    ) {
        val transactionValues = ContentValues().apply {
            put("Quantity", newQuantity)
        }
        db.update(
            "Transactions",
            transactionValues,
            "TransactionID = ?",
            arrayOf(transactionId.toString()),
        )
        db.execSQL(
            "UPDATE Concerts SET Stock = Stock - ? WHERE ConcertID = ?",
            arrayOf(delta.toString(), concertId.toString()),
        )
    }

    private fun parseTransactionItem(cursor: Cursor): TransactionItem {
        return TransactionItem(
            transactionId = cursor.getLong(cursor.getColumnIndexOrThrow("TransactionID")),
            quantity = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity")),
            concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("Title")),
            venue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")),
            city = cursor.getString(cursor.getColumnIndexOrThrow("City")),
            date = cursor.getString(cursor.getColumnIndexOrThrow("Date")),
            image = cursor.getString(cursor.getColumnIndexOrThrow("Image")),
            stock = cursor.getInt(cursor.getColumnIndexOrThrow("Stock")),
        )
    }
}
