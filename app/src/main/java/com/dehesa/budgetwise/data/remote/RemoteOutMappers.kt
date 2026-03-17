package com.dehesa.budgetwise.data.remote

import com.dehesa.budgetwise.data.model.Transaction
import com.dehesa.budgetwise.data.remote.dto.TransactionIn

fun Transaction.toRemoteIn(now: Long = System.currentTimeMillis()): TransactionIn {
    return TransactionIn(
        id = id,
        type = type,
        amount = amount,
        category = category,
        note = note,
        date = date,
        created_at = now,
        updated_at = now
    )
}