package com.dehesa.budgetwise.data.remote

import com.dehesa.budgetwise.data.local.TransactionEntity
import com.dehesa.budgetwise.data.model.Transaction
import com.dehesa.budgetwise.data.remote.dto.TransactionOut

fun TransactionOut.toModel(): Transaction {
    return Transaction(
        id = id,
        type = type,
        amount = amount,
        category = category,
        note = note,
        date = date
    )
}

fun Transaction.toEntity(localUserId: String): TransactionEntity {
    return TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        category = category,
        note = note,
        date = date,
        localUserId = localUserId
    )
}
