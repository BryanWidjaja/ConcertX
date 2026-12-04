package com.example.concertx.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.model.PurchaseResult
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.data.model.UpdateResult

class TransactionDao(private val dbHelper: DatabaseHelper) {

    fun purchase(userId: Long, concertId: Int, quantity: Int): PurchaseResult {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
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
            val transactionId = db.insert("Transactions", null, values)
            if (transactionId == -1L) {
                return PurchaseResult.Error("Failed to record transaction")
            }

            val updatedRows = decrementStock(db, concertId, quantity)
            if (updatedRows == 0) {
                return PurchaseResult.OutOfStock(currentStock)
            }

            db.setTransactionSuccessful()
            return PurchaseResult.Success(transactionId)
        } catch (error: SQLException) {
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
                c.Date, c.Image, c.Stock, c.Price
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
            val cursor = findTransactionWithStock(db, transactionId)

            if (!cursor.moveToFirst()) {
                cursor.close()
                return UpdateResult.Error("Transaction not found")
            }

            val oldQuantity = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity"))
            val stock = cursor.getInt(cursor.getColumnIndexOrThrow("Stock"))
            val concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID"))
            cursor.close()

            val delta = newQuantity - oldQuantity
            if (delta == 0) {
                db.setTransactionSuccessful()
                return UpdateResult.Success(newQuantity)
            }

            if (delta > stock) {
                return UpdateResult.TooMany(stock + oldQuantity)
            }

            writeQuantity(db, transactionId, concertId, newQuantity, delta)

            db.setTransactionSuccessful()
            return UpdateResult.Success(newQuantity)
        } catch (error: SQLException) {
            return UpdateResult.Error(error.message ?: "Database update failed")
        } finally {
            db.endTransaction()
        }
    }

    fun delete(transactionId: Long): Boolean {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.rawQuery(
                "SELECT UserID, ConcertID, Quantity FROM Transactions WHERE TransactionID = ?",
                arrayOf(transactionId.toString()),
            )
            if (!cursor.moveToFirst()) {
                cursor.close()
                return false
            }

            val concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID"))
            val quantity = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity"))
            cursor.close()

            db.execSQL(
                "UPDATE Concerts SET Stock = Stock + ? WHERE ConcertID = ?",
                arrayOf(quantity.toString(), concertId.toString()),
            )
            db.delete("Transactions", "TransactionID = ?", arrayOf(transactionId.toString()))

            db.setTransactionSuccessful()
            return true
        } catch (error: SQLException) {
            return false
        } finally {
            db.endTransaction()
        }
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

    private fun findTransactionWithStock(db: SQLiteDatabase, transactionId: Long): Cursor {
        return db.rawQuery(
            """
            SELECT t.UserID, t.Quantity, c.Stock, c.ConcertID
            FROM Transactions t
            JOIN Concerts c ON c.ConcertID = t.ConcertID
            WHERE t.TransactionID = ?
            """.trimIndent(),
            arrayOf(transactionId.toString()),
        )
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
            price = cursor.getInt(cursor.getColumnIndexOrThrow("Price")),
        )
    }
}
