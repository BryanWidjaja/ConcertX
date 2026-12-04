package com.example.concertx.data.model

data class User(
    val userId: Long,
    val username: String,
    val passwordHash: String,
    val email: String,
    val phoneNumber: String,
)
