package com.dehesa.budgetwise.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TransactionDao {

    // --- Global (legacy). Mantengo por compatibilidad ---
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    // --- Por usuario (lo que vamos a usar desde ahora) ---
    @Query("SELECT * FROM transactions WHERE localUserId = :userId ORDER BY date DESC")
    suspend fun getAllByUser(userId: String): List<TransactionEntity>

    @Query("DELETE FROM transactions WHERE localUserId = :userId")
    suspend fun deleteAllByUser(userId: String)

    @Query("DELETE FROM transactions WHERE id = :id AND localUserId = :userId")
    suspend fun deleteByIdForUser(id: String, userId: String)



    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity)
}
