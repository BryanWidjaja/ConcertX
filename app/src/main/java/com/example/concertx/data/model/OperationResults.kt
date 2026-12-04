package com.example.concertx.data.model

sealed class PurchaseResult {
    data class Success(val purchaseId: Long) : PurchaseResult()
    data class OutOfStock(val stockLeft: Int) : PurchaseResult()
    data class Error(val message: String) : PurchaseResult()
}

sealed class UpdateResult {
    data class Success(val newQuantity: Int) : UpdateResult()
    data class TooMany(val maxAllowed: Int) : UpdateResult()
    data class Error(val message: String) : UpdateResult()
}
