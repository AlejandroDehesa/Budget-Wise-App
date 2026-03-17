package com.dehesa.budgetwise.data.local
// Paquete de la capa local (Room). Aquí vive el DAO que accede a la tabla "users".

import androidx.room.Dao
// Anotación de Room que marca esta interfaz como un DAO (Data Access Object).

import androidx.room.Insert
// Anotación para declarar operaciones de inserción en la BD.

import androidx.room.OnConflictStrategy
// Enum para definir qué hacer si hay conflicto (misma PK/índice único) al insertar.

import androidx.room.Query
// Anotación para declarar consultas SQL directas.

@Dao
interface UserDao {
    // DAO responsable de todas las operaciones sobre la tabla "users"
    // (la tabla la define UserEntity, normalmente con @Entity(tableName="users")).

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    // Insert con estrategia REPLACE:
    // - Si insertas un usuario con una PK ya existente, Room reemplaza el registro anterior.
    // - Esto es útil para "upsert" simple (insertar o actualizar).
    suspend fun insert(user: UserEntity)
    // Función suspend: se ejecuta en corrutinas (no bloquea el hilo principal).
    // Inserta un UserEntity en la BD.

    @Query("SELECT COUNT(*) FROM users WHERE username = :username")
    // Consulta que cuenta cuántos usuarios hay con ese username.
    // Se usa típicamente para validaciones ("¿existe ya?").
    suspend fun exists(username: String): Int
    // Devuelve un entero (0 si no existe, 1 o más si existe).
    // Nota: si username fuese UNIQUE debería ser 0 o 1.

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    // Recupera el primer usuario que coincida por username.
    // LIMIT 1: garantiza que no trae más de un registro aunque hubiera duplicados.
    suspend fun getByUsername(username: String): UserEntity?
    // Devuelve UserEntity o null si no existe.

    // ✅ NUEVO: buscar por PK real (localUserId)
    @Query("SELECT * FROM users WHERE localUserId = :id LIMIT 1")
    // Busca usuario por localUserId.
    // Este id es el que genera la app (UUID) y es la PK real en Room.
    suspend fun getByLocalUserId(id: String): UserEntity?
    // Devuelve UserEntity o null si no existe ese localUserId.

    // ✅ NUEVO: buscar por remoteUserId (lo que te devuelve el backend)
    @Query("SELECT * FROM users WHERE remoteUserId = :rid LIMIT 1")
    // Busca usuario por remoteUserId.
    // remoteUserId es el id asignado por el backend (Railway) y se guarda en Room para vincular.
    suspend fun getByRemoteUserId(rid: String): UserEntity?
    // Devuelve UserEntity o null si no existe ese remoteUserId en la BD local.
}