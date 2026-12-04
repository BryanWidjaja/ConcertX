package com.example.concertx.data.local.dao

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.model.User

class UserDao(private val dbHelper: DatabaseHelper) {

    fun insert(username: String, passwordHash: String, email: String, phone: String): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("Username", username.trim())
            put("Password", passwordHash)
            put("Email", email.trim())
            put("PhoneNumber", phone.trim())
        }
        return try {
            db.insertOrThrow("Users", null, values)
        } catch (error: SQLiteConstraintException) {
            -1L
        }
    }

    fun existsByUsername(username: String): Boolean {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT 1 FROM Users WHERE Username = ? LIMIT 1",
            arrayOf(username.trim()),
        )
        return cursor.use { it.moveToFirst() }
    }

    fun findByUsername(username: String): User? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT UserID, Username, Password, Email, PhoneNumber FROM Users WHERE Username = ?",
            arrayOf(username.trim()),
        )
        return cursor.use { queryResult ->
            if (queryResult.moveToFirst()) {
                parseUser(queryResult)
            } else {
                null
            }
        }
    }

    fun findById(id: Long): User? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT UserID, Username, Password, Email, PhoneNumber FROM Users WHERE UserID = ?",
            arrayOf(id.toString()),
        )
        return cursor.use { queryResult ->
            if (queryResult.moveToFirst()) {
                parseUser(queryResult)
            } else {
                null
            }
        }
    }

    private fun parseUser(cursor: Cursor): User {
        return User(
            userId = cursor.getLong(cursor.getColumnIndexOrThrow("UserID")),
            username = cursor.getString(cursor.getColumnIndexOrThrow("Username")),
            passwordHash = cursor.getString(cursor.getColumnIndexOrThrow("Password")),
            email = cursor.getString(cursor.getColumnIndexOrThrow("Email")),
            phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow("PhoneNumber")),
        )
    }
}
