package com.example.concertx.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(
    context: Context,
    databaseName: String? = DATABASE_NAME,
) : SQLiteOpenHelper(context, databaseName, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "concertx.db"
        const val DATABASE_VERSION = 1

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
                Username TEXT NOT NULL COLLATE NOCASE UNIQUE CHECK (length(trim(Username)) > 0),
                Password TEXT NOT NULL CHECK (length(Password) <= 255),
                Email TEXT NOT NULL,
                PhoneNumber TEXT NOT NULL
            );
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE Concerts (
                ConcertID INTEGER PRIMARY KEY,
                Title TEXT NOT NULL,
                Artist TEXT NOT NULL,
                Venue TEXT NOT NULL,
                City TEXT NOT NULL,
                Latitude REAL NOT NULL CHECK (Latitude BETWEEN -90 AND 90),
                Longitude REAL NOT NULL CHECK (Longitude BETWEEN -180 AND 180),
                Date TEXT NOT NULL,
                Price INTEGER NOT NULL CHECK (Price >= 0),
                Stock INTEGER NOT NULL CHECK (Stock >= 0),
                Image TEXT NOT NULL,
                Description TEXT NOT NULL
            );
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE Transactions (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserID INTEGER NOT NULL REFERENCES Users(UserID) ON DELETE CASCADE,
                ConcertID INTEGER NOT NULL REFERENCES Concerts(ConcertID) ON DELETE RESTRICT,
                Quantity INTEGER NOT NULL CHECK (Quantity > 0)
            );
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_trx_user ON Transactions(UserID);")
        db.execSQL("CREATE INDEX idx_trx_concert ON Transactions(ConcertID);")
        db.execSQL("CREATE INDEX idx_concert_title ON Concerts(Title);")
        db.execSQL("CREATE INDEX idx_concert_artist ON Concerts(Artist);")
        db.execSQL("CREATE INDEX idx_concert_city ON Concerts(City);")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}
