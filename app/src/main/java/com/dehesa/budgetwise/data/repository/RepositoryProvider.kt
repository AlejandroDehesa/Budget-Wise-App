package com.dehesa.budgetwise.data.repository
// Paquete de repositorios y proveedor de dependencias.
// Aquí se centraliza la creación de repositorios y componentes clave (DB y sesión).

import android.content.Context
// Context se usa para acceder a applicationContext, necesario para Room y SharedPreferences.

import com.dehesa.budgetwise.data.local.BudgetWiseDatabase
// Importamos la base de datos Room de la app para acceder a los DAOs.

import com.dehesa.budgetwise.data.session.SessionManager
// Importamos el gestor de sesión (SharedPreferences) para mantener userId/remoteUserId, etc.

object RepositoryProvider {
    // "Service Locator" muy simple.
    // Objetivo: crear y devolver instancias de repositorios (y SessionManager) desde un único sitio
    // para evitar repetir el boilerplate en pantallas/VMs.

    private fun db(context: Context) =
        BudgetWiseDatabase.getInstance(context.applicationContext)
    // Función privada que devuelve la instancia singleton de Room.
    // Se fuerza applicationContext para evitar fugas de memoria.

    fun provideTransactionRepository(context: Context): TransactionRepository {
        // Crea el TransactionRepository pasando el TransactionDao de Room.
        // Este repo encapsula CRUD local de transacciones (y según tu arquitectura, puede coordinar sync remoto).
        return TransactionRepository(db(context).transactionDao())
    }

    fun provideUserRepository(context: Context): UserRepository {
        // Crea el UserRepository pasando el UserDao de Room.
        // Este repo encapsula auth local, link remoto (remoteUserId) y operaciones de usuario.
        return UserRepository(db(context).userDao())
    }

    fun provideSessionManager(context: Context): SessionManager {
        // Crea un SessionManager para leer/escribir el estado de sesión en SharedPreferences.
        // applicationContext evita leaks y asegura que vive más que una Activity.
        return SessionManager(context.applicationContext)
    }
}