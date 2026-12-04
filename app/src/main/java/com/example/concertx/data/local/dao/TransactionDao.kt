package com.example.concertx.data.local.dao

import android.content.ContentValues
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.model.PurchaseResult
import com.example.concertx.data.model.TransactionItem
import com.example.concertx.data.model.UpdateResult

class TransactionDao(private val dbHelper: DatabaseHelper) {

    fun purchase(userId: Long, concertId: Int, qty: Int): PurchaseResult {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val stockCursor = db.rawQuery(
                "SELECT Stock FROM Concerts WHERE ConcertID = ?",
                arrayOf(concertId.toString())
            )
            val currentStock = stockCursor.use {
                if (it.moveToFirst()) it.getInt(0) else -1
            }

            if (currentStock < 0) {
                return PurchaseResult.Error("Concert not found")
            }
            if (qty > currentStock) {
                return PurchaseResult.OutOfStock(currentStock)
            }

            val values = ContentValues().apply {
                put("UserID", userId)
                put("ConcertID", concertId)
                put("Quantity", qty)
            }
            val trxId = db.insert("Transactions", null, values)
            if (trxId == -1L) {
                return PurchaseResult.Error("Failed to record transaction")
            }

            val updatedRows = db.compileStatement(
                "UPDATE Concerts SET Stock = Stock - $qty WHERE ConcertID = $concertId AND Stock >= $qty"
            ).executeUpdateDelete()

            if (updatedRows == 0) {
                return PurchaseResult.OutOfStock(currentStock)
            }

            db.setTransactionSuccessful()
            return PurchaseResult.Success(trxId)
        } catch (e: Exception) {
            return PurchaseResult.Error(e.message ?: "Database error")
        } finally {
            db.endTransaction()
        }
    }

    fun getForUser(userId: Long): List<TransactionItem> {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            """
            SELECT t.TransactionID, t.Quantity, c.ConcertID, c.Title, c.Venue, c.City, c.Date, c.Image, c.Stock, c.Price
            FROM Transactions t
            JOIN Concerts c ON c.ConcertID = t.ConcertID
            WHERE t.UserID = ?
            ORDER BY t.TransactionID DESC
            """.trimIndent(),
            arrayOf(userId.toString())
        )
        val list = mutableListOf<TransactionItem>()
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    TransactionItem(
                        transactionId = it.getLong(it.getColumnIndexOrThrow("TransactionID")),
                        quantity = it.getInt(it.getColumnIndexOrThrow("Quantity")),
                        concertId = it.getInt(it.getColumnIndexOrThrow("ConcertID")),
                        title = it.getString(it.getColumnIndexOrThrow("Title")),
                        venue = it.getString(it.getColumnIndexOrThrow("Venue")),
                        city = it.getString(it.getColumnIndexOrThrow("City")),
                        date = it.getString(it.getColumnIndexOrThrow("Date")),
                        image = it.getString(it.getColumnIndexOrThrow("Image")),
                        stock = it.getInt(it.getColumnIndexOrThrow("Stock")),
                        price = it.getInt(it.getColumnIndexOrThrow("Price"))
                    )
                )
            }
        }
        return list
    }

    fun updateQuantity(transactionId: Long, newQty: Int): UpdateResult {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.rawQuery(
                """
                SELECT t.UserID, t.Quantity, c.Stock, c.ConcertID 
                FROM Transactions t 
                JOIN Concerts c ON c.ConcertID = t.ConcertID 
                WHERE t.TransactionID = ?
                """.trimIndent(),
                arrayOf(transactionId.toString())
            )

            if (!cursor.moveToFirst()) {
                cursor.close()
                return UpdateResult.Error("Transaction not found")
            }

            val oldQty = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity"))
            val stock = cursor.getInt(cursor.getColumnIndexOrThrow("Stock"))
            val concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID"))
            cursor.close()

            val delta = newQty - oldQty
            if (delta == 0) {
                db.setTransactionSuccessful()
                return UpdateResult.Success(newQty)
            }

            if (delta > stock) {
                return UpdateResult.TooMany(stock + oldQty)
            }

            val trxValues = ContentValues().apply {
                put("Quantity", newQty)
            }
            db.update("Transactions", trxValues, "TransactionID = ?", arrayOf(transactionId.toString()))

            // UPDATE Concerts SET Stock = Stock - delta
            db.execSQL(
                "UPDATE Concerts SET Stock = Stock - ? WHERE ConcertID = ?",
                arrayOf(delta.toString(), concertId.toString())
            )

            db.setTransactionSuccessful()
            return UpdateResult.Success(newQty)
        } catch (e: Exception) {
            return UpdateResult.Error(e.message ?: "Database update failed")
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
                arrayOf(transactionId.toString())
            )
            if (!cursor.moveToFirst()) {
                cursor.close()
                return false
            }

            val concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID"))
            val qty = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity"))
            cursor.close()

            // Restore stock
            db.execSQL(
                "UPDATE Concerts SET Stock = Stock + ? WHERE ConcertID = ?",
                arrayOf(qty.toString(), concertId.toString())
            )

            // Delete transaction row
            db.delete("Transactions", "TransactionID = ?", arrayOf(transactionId.toString()))

            db.setTransactionSuccessful()
            return true
        } catch (e: Exception) {
            return false
        } finally {
            db.endTransaction()
        }
    }
}
