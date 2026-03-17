package com.dehesa.budgetwise.data.local
// Paquete donde vive toda la capa local (Room) de la app: BD, DAOs y entidades.

import android.content.Context
// Context se usa para obtener el applicationContext necesario para crear/abrir la base de datos.

import androidx.room.Database
// Anotación de Room para declarar la configuración de la base de datos (entidades, versión, etc.).

import androidx.room.Room
// Clase “builder” de Room para construir instancias de la base de datos.

import androidx.room.RoomDatabase
// Clase base que debe extender cualquier base de datos Room.

@Database(
    entities = [TransactionEntity::class, UserEntity::class],
    // Lista de entidades (tablas) que Room gestionará dentro de esta base de datos.
    // - TransactionEntity: tabla de transacciones.
    // - UserEntity: tabla de usuarios.

    version = 4, // ✅ SUBIDO (antes 3)
    // Versión del esquema de la BD. Room usa este número para controlar migraciones.
    // Si cambias entidades/columnas/índices, normalmente debes aumentar esta versión.

    exportSchema = false
    // Si fuera true, Room exportaría el esquema a un archivo para versionarlo.
    // Aquí está desactivado (no se genera/exporta schema).
)
abstract class BudgetWiseDatabase : RoomDatabase() {
    // Clase abstracta que representa la BD Room.
    // Room generará la implementación concreta en tiempo de compilación.

    abstract fun transactionDao(): TransactionDao
    // Método abstracto para obtener el DAO de transacciones (operaciones CRUD sobre TransactionEntity).

    abstract fun userDao(): UserDao
    // Método abstracto para obtener el DAO de usuarios (operaciones CRUD sobre UserEntity).

    companion object {
        // Companion object = “singleton holder” para exponer getInstance() como acceso global.

        @Volatile private var INSTANCE: BudgetWiseDatabase? = null
        // Instancia singleton de la BD.
        // @Volatile asegura visibilidad entre hilos (threads): si un hilo actualiza INSTANCE,
        // los demás hilos ven el valor actualizado.

        fun getInstance(context: Context): BudgetWiseDatabase {
            // Método público para obtener una única instancia de la BD (patrón singleton).
            // Se pasa un Context para construir la BD si aún no existe.

            return INSTANCE ?: synchronized(this) {
                // Si INSTANCE no existe, entramos en un bloque synchronized para evitar
                // que dos hilos creen dos instancias a la vez.

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    // Usamos applicationContext para evitar fugas de memoria (leaks)
                    // por mantener referencias a Activities/Views.

                    BudgetWiseDatabase::class.java,
                    // Clase de la base de datos (Room la usa para generar la implementación).

                    "budgetwise.db"
                    // Nombre del archivo SQLite que se creará en el dispositivo.
                )
                    // ✅ PLAN A: si cambia schema, borra y recrea la BD (evita crash por hash)
                    .fallbackToDestructiveMigration()
                    // Estrategia: si Room detecta que la versión cambió y NO hay migración declarada,
                    // en vez de crashear, elimina la BD y la recrea de cero.
                    // Pros: evita crashes durante desarrollo/iteración rápida.
                    // Contras: pierdes datos locales si hay cambios de esquema sin migración.

                    .build()
                // Construye la instancia final de la BD.

                INSTANCE = instance
                // Guardamos la instancia creada en el singleton para reutilizarla.

                instance
                // Devolvemos la instancia.
            }
        }
    }
}