package com.example.concertx.data.model

data class Concert(
    val concertId: Int,
    val title: String,
    val artist: String,
    val venue: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val date: String,
    val price: Int,
    val stock: Int,
    val image: String,
    val description: String,
)
