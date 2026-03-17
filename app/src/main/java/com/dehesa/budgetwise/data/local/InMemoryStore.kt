package com.dehesa.budgetwise.data.local

import androidx.compose.runtime.mutableStateListOf
import com.dehesa.budgetwise.data.model.Transaction

object InMemoryStore {

    // Lista de movimientos en memoria
    val transactions = mutableStateListOf<Transaction>()

}
