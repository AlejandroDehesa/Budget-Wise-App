package com.dehesa.budgetwise.data.model

data class Transaction(
    val id: String,
    val type: String,
    val amount: Double,
    val category: String,
    val note: String,
    val date: String
)