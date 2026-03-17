package com.dehesa.budgetwise.data.remote.dto
data class TransactionIn(
    val id: String,
    val type: String,
    val amount: Double,
    val category: String,
    val note: String,
    val date: String,
    val created_at: Long,
    val updated_at: Long
)

data class TransactionOut(
    val id: String,
    val user_id: String,
    val type: String,
    val amount: Double,
    val category: String,
    val note: String,
    val date: String,
    val created_at: Long,
    val updated_at: Long
)