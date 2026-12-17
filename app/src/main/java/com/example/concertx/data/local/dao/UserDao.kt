package com.example.concertx.data.local.dao

import android.content.ContentValues
import android.database.Cursor

import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.model.User

class UserDao(private val dbHelper: DatabaseHelper) {

    fun insert(username: String, password: String, email: String, phoneNumber: String): Long {
        val values = ContentValues().apply {
            put("Username", username)
            put("Password", password)
            put("Email", email)
            put("PhoneNumber", phoneNumber)
        }
        return dbHelper.writableDatabase.insert("Users", null, values)
    }

    fun findByUsername(username: String): User? {
        val cursor = dbHelper.readableDatabase.rawQuery(
            "SELECT UserID, Username, Password, Email, PhoneNumber FROM Users WHERE Username = ?",
            arrayOf(username),
        )
        return cursor.use { rows ->
            if (rows.moveToFirst()) parseUser(rows) else null
        }
    }

    fun findById(userId: Long): User? {
        val cursor = dbHelper.readableDatabase.rawQuery(
            "SELECT UserID, Username, Password, Email, PhoneNumber FROM Users WHERE UserID = ?",
            arrayOf(userId.toString()),
        )
        return cursor.use { rows ->
            if (rows.moveToFirst()) parseUser(rows) else null
        }
    }

    private fun parseUser(cursor: Cursor): User {
        return User(
            userId = cursor.getLong(cursor.getColumnIndexOrThrow("UserID")),
            username = cursor.getString(cursor.getColumnIndexOrThrow("Username")),
            password = cursor.getString(cursor.getColumnIndexOrThrow("Password")),
            email = cursor.getString(cursor.getColumnIndexOrThrow("Email")),
            phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow("PhoneNumber")),
        )
    }
}
