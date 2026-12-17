package com.example.concertx.data.model

data class TransactionItem(
    val transactionId: Long,
    val title: String,
    val venue: String,
    val city: String,
    val date: String,
    val image: String,
    val quantity: Int,
)
