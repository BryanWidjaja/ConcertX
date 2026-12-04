package com.example.concertx.data.local.dao

import android.content.ContentValues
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
        } catch (e: SQLiteConstraintException) {
            -1L
        }
    }

    fun existsByUsername(username: String): Boolean {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT 1 FROM Users WHERE Username = ? LIMIT 1",
            arrayOf(username.trim())
        )
        val exists = cursor.use { it.moveToFirst() }
        return exists
    }

    fun findByUsername(username: String): User? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT UserID, Username, Password, Email, PhoneNumber FROM Users WHERE Username = ?",
            arrayOf(username.trim())
        )
        return cursor.use {
            if (it.moveToFirst()) {
                User(
                    userId = it.getLong(it.getColumnIndexOrThrow("UserID")),
                    username = it.getString(it.getColumnIndexOrThrow("Username")),
                    passwordHash = it.getString(it.getColumnIndexOrThrow("Password")),
                    email = it.getString(it.getColumnIndexOrThrow("Email")),
                    phoneNumber = it.getString(it.getColumnIndexOrThrow("PhoneNumber"))
                )
            } else {
                null
            }
        }
    }

    fun findById(id: Long): User? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT UserID, Username, Password, Email, PhoneNumber FROM Users WHERE UserID = ?",
            arrayOf(id.toString())
        )
        return cursor.use {
            if (it.moveToFirst()) {
                User(
                    userId = it.getLong(it.getColumnIndexOrThrow("UserID")),
                    username = it.getString(it.getColumnIndexOrThrow("Username")),
                    passwordHash = it.getString(it.getColumnIndexOrThrow("Password")),
                    email = it.getString(it.getColumnIndexOrThrow("Email")),
                    phoneNumber = it.getString(it.getColumnIndexOrThrow("PhoneNumber"))
                )
            } else {
                null
            }
        }
    }
}
