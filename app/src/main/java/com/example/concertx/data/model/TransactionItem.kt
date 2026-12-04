package com.example.concertx.data.model

data class TransactionItem(
    val transactionId: Long,
    val quantity: Int,
    val concertId: Int,
    val title: String,
    val venue: String,
    val city: String,
    val date: String,
    val image: String,
    val stock: Int = 0,
    val price: Int = 0,
)
