package com.example.concertx.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

private const val DATABASE_NAME = "concertx.db"
private const val DATABASE_VERSION = 1

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        @Volatile
        private var instance: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: DatabaseHelper(context.applicationContext).also { instance = it }
            }
        }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE Users (
                UserID INTEGER PRIMARY KEY AUTOINCREMENT,
                Username TEXT NOT NULL COLLATE NOCASE UNIQUE,
                Password TEXT NOT NULL,
                Email TEXT NOT NULL,
                PhoneNumber TEXT NOT NULL
            );
            """,
        )
        db.execSQL(
            """
            CREATE TABLE Concerts (
                ConcertID INTEGER PRIMARY KEY,
                Title TEXT NOT NULL,
                Artist TEXT NOT NULL,
                Venue TEXT NOT NULL,
                City TEXT NOT NULL,
                Latitude REAL NOT NULL,
                Longitude REAL NOT NULL,
                Date TEXT NOT NULL,
                Price INTEGER NOT NULL,
                Stock INTEGER NOT NULL,
                Image TEXT NOT NULL,
                Description TEXT NOT NULL
            );
            """,
        )
        db.execSQL(
            """
            CREATE TABLE Transactions (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserID INTEGER NOT NULL REFERENCES Users(UserID),
                ConcertID INTEGER NOT NULL REFERENCES Concerts(ConcertID),
                Quantity INTEGER NOT NULL
            );
            """,
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS Transactions")
        db.execSQL("DROP TABLE IF EXISTS Concerts")
        db.execSQL("DROP TABLE IF EXISTS Users")
        onCreate(db)
    }
}
