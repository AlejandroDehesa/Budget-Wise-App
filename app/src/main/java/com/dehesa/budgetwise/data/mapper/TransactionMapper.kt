package com.dehesa.budgetwise.data.mapper

import com.dehesa.budgetwise.data.local.TransactionEntity
import com.dehesa.budgetwise.data.model.Transaction

fun TransactionEntity.toModel(): Transaction {
    return Transaction(
        id = id,
        type = type,
        amount = amount,
        category = category,
        note = note,
        date = date
    )
}

// ✅ Ahora exige el userId para poder crear la entidad correctamente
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
