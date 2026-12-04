package com.example.concertx.data.model

sealed class PurchaseResult {
    data object Success : PurchaseResult()
    data class OutOfStock(val stockLeft: Int) : PurchaseResult()
    data class Error(val message: String) : PurchaseResult()
}

sealed class UpdateResult {
    data object Success : UpdateResult()
    data class TooMany(val maxAllowed: Int) : UpdateResult()
    data class Error(val message: String) : UpdateResult()
}
