package com.dehesa.budgetwise.data.repository
// Paquete de repositorios. Un repositorio es una capa intermedia entre la app (UI/VM)
// y la fuente de datos (Room / red / etc.). Aquí este repo trabaja con Room (TransactionDao).

import com.dehesa.budgetwise.data.local.TransactionDao
// DAO de Room que contiene las queries SQL para la tabla de transacciones.

import com.dehesa.budgetwise.data.local.TransactionEntity
// Entidad Room que representa la fila/registro en la tabla "transactions".

import com.dehesa.budgetwise.data.model.Transaction
// Modelo de dominio usado por la app (UI/capa de negocio). No depende de Room.

class TransactionRepository(
    private val dao: TransactionDao
    // Dependencia: el DAO (Room) que hace el acceso real a SQLite.
) {
    // --- Global (legacy). Lo dejo por compatibilidad ---
    // Esta sección mantiene métodos antiguos (sin scoping por usuario).
    // Se mantiene para no romper pantallas/código previo, pero NO es el flujo recomendado.

    suspend fun getAll(): List<Transaction> {
        // Devuelve todas las transacciones de la BD (sin filtrar por usuario).
        // "Legacy": si hay multiusuario, esto mezcla datos.
        return dao.getAll().map { it.toModel() }
        // dao.getAll() -> List<TransactionEntity>
        // map { it.toModel() } convierte cada entidad a modelo de dominio Transaction.
    }

    suspend fun insert(transaction: Transaction) {
        // Inserta una transacción usando el flujo legacy (sin userId real).
        // ⚠️ Legacy: no asigna userId (evitar usarlo en pantallas nuevas)
        dao.insert(transaction.toEntity(localUserId = "legacy"))
        // Se fuerza localUserId="legacy" para que compile y guarde algo,
        // pero no es válido si quieres filtrar por usuario real.
    }

    suspend fun deleteById(id: String) {
        // Borra una transacción por id (legacy).
        // Dependiendo de cómo esté el DAO, esto podría borrar aunque no sea del usuario actual.
        dao.deleteById(id)
    }

    suspend fun deleteAll() = dao.deleteAll()
    // Borra todas las transacciones (legacy). Muy peligroso en multiusuario.
    // Se mantiene por compatibilidad, pero mejor usar deleteAllByUser().

    // --- Por usuario (lo que vamos a usar desde ahora) ---
    // Esta sección es la correcta para el enfoque multiusuario/offline-first:
    // todas las operaciones están "scopeadas" al localUserId del usuario actual.

    suspend fun getAllByUser(userId: String): List<Transaction> {
        // Devuelve transacciones SOLO del usuario indicado (localUserId).
        return dao.getAllByUser(userId).map { it.toModel() }
        // dao.getAllByUser(userId) -> List<TransactionEntity> filtradas por userId
        // map -> convertimos a modelo Transaction.
    }

    suspend fun insertForUser(transaction: Transaction, userId: String) {
        // Inserta una transacción para un usuario concreto (localUserId).
        dao.insert(transaction.toEntity(localUserId = userId))
        // Convertimos a TransactionEntity incluyendo localUserId correcto.
    }

    suspend fun deleteByIdForUser(id: String, userId: String) {
        // Borra una transacción SOLO si pertenece a ese usuario.
        // Esto evita borrar por error transacciones de otros usuarios.
        dao.deleteByIdForUser(id, userId)
    }

    suspend fun deleteAllByUser(userId: String) {
        // Borra todas las transacciones de un usuario concreto.
        dao.deleteAllByUser(userId)
    }

    // --- Mapeos internos (sin mapper externo) ---
    // Conversión entre:
    // - TransactionEntity (persistencia/Room)
    // - Transaction (modelo de dominio)
    //
    // Se hace aquí dentro para mantenerlo simple y evitar dependencias adicionales.

    private fun TransactionEntity.toModel(): Transaction {
        // Convierte una entidad Room en el modelo de dominio Transaction.
        return Transaction(
            id = id,
            type = type,
            amount = amount,
            category = category,
            note = note,
            date = date
            // Nota: no exponemos localUserId en el modelo de dominio aquí.
            // El scoping se hace "por fuera" al consultar por usuario.
        )
    }

    private fun Transaction.toEntity(localUserId: String): TransactionEntity {
        // Convierte el modelo de dominio Transaction en entidad Room, añadiendo localUserId.
        return TransactionEntity(
            id = id,
            type = type,
            amount = amount,
            category = category,
            note = note,
            date = date,
            localUserId = localUserId
            // localUserId es clave para que cada transacción pertenezca al usuario correcto en la BD local.
        )
    }
}