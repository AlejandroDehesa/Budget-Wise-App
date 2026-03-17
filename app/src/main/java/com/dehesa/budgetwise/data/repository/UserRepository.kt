package com.dehesa.budgetwise.data.repository
// Paquete de repositorios.
// UserRepository es la pieza central para:
// - autenticación local (Room) offline-first
// - vinculación con backend (Railway) para multi-dispositivo
// - sincronización mínima del estado del usuario (remoteUserId + syncStatus)

import com.dehesa.budgetwise.data.local.UserDao
// DAO de Room para acceder a la tabla de usuarios (users).

import com.dehesa.budgetwise.data.local.UserEntity
// Entidad Room que representa un usuario en la base de datos local.

import com.dehesa.budgetwise.data.remote.RemoteDataSource
// Fuente de datos remota (Retrofit encapsulado) para login/signup/reset en Railway.

import java.util.UUID
// UUID se usa para generar localUserId únicos en el dispositivo (PK real en Room).

class UserRepository(
    private val dao: UserDao,
    // Dependencia local: UserDao (Room) para persistencia y consultas offline.

    private val remote: RemoteDataSource = RemoteDataSource()
    // Dependencia remota: RemoteDataSource para llamadas al backend.
    // Tiene default = RemoteDataSource() (no Hilt, creación simple).
) {

    // --------- LOCAL AUTH (offline-first) ---------
    // Aquí se implementa la autenticación que debe funcionar SIEMPRE aunque no haya internet.

    suspend fun registerLocal(username: String, password: String): Result<UserEntity> {
        // Registro local:
        // - valida inputs
        // - comprueba duplicados por username
        // - crea UserEntity con localUserId nuevo
        // - lo inserta en Room
        // - marca syncStatus=PENDING porque todavía no está vinculado con el backend

        val u = username.trim()
        // Normalizamos quitando espacios al inicio/fin.

        val p = password.trim()
        // Normalizamos contraseña quitando espacios al inicio/fin.

        if (u.isBlank()) return Result.failure(Exception("Email obligatorio"))
        // Validación: email/username obligatorio.

        if (p.length < 4) return Result.failure(Exception("Contraseña demasiado corta"))
        // Validación mínima: contraseña >= 4 caracteres.

        val already = dao.exists(u) > 0
        // Comprobamos si ya existe un usuario con ese username en Room.
        // dao.exists devuelve COUNT(*), por eso se compara > 0.

        if (already) return Result.failure(Exception("Ya existe una cuenta con ese email"))
        // Si existe, devolvemos error (Result.failure).

        val now = System.currentTimeMillis()
        // Timestamp actual. Se usa para createdAt y updatedAt.

        val user = UserEntity(
            localUserId = UUID.randomUUID().toString(),
            // localUserId = PK real de Room. Se genera en el dispositivo.

            username = u,
            // Username/email normalizado.

            password = p,
            // Contraseña guardada localmente (en este proyecto está en texto plano).

            createdAt = now,
            // Fecha de creación local.

            updatedAt = now,
            // Fecha última actualización local.

            remoteUserId = null,
            // remoteUserId todavía no existe porque aún no se ha creado/vinculado en backend.

            syncStatus = "PENDING"
            // Estado de sync: pendiente de vincular con backend (best-effort).
        )

        dao.insert(user)
        // Insert en Room con REPLACE, así que actúa como upsert si hiciera falta.

        return Result.success(user)
        // Devolvemos el usuario recién creado como éxito.
    }

    suspend fun loginLocal(username: String, password: String): Result<UserEntity> {
        // Login local (offline):
        // - valida inputs
        // - busca por username en Room
        // - compara password
        // - devuelve Result.success o Result.failure

        val u = username.trim()
        // Normalizamos username.

        val p = password.trim()
        // Normalizamos password.

        if (u.isBlank() || p.isBlank()) {
            // Validación: ambos campos obligatorios.
            return Result.failure(Exception("Rellena email y contraseña"))
        }

        val user = dao.getByUsername(u) ?: return Result.failure(Exception("Credenciales incorrectas"))
        // Buscamos el usuario en Room.
        // Si no existe, devolvemos error genérico para no filtrar info.

        return if (user.password == p) Result.success(user)
        // Si la contraseña coincide, login OK.

        else Result.failure(Exception("Credenciales incorrectas"))
        // Si no coincide, error.
    }

    suspend fun existsByUsername(username: String): Boolean =
        dao.exists(username.trim()) > 0
    // Método auxiliar: devuelve true si existe un usuario con ese username en Room.

    // ✅ NUEVO (solo lectura UI): para enseñar "Usuario" en Ajustes
    suspend fun getUserByLocalUserId(localUserId: String): UserEntity? =
        dao.getByLocalUserId(localUserId)
    // Getter de solo lectura: se usa en UI (Settings) para mostrar el username/email del usuario logueado.
    // No modifica nada, solo consulta por PK real (localUserId).

    /**
     * ✅ NUEVO: Login REMOTO + upsert LOCAL (Room) para multi-dispositivo
     *
     * - Intenta login remoto (Railway).
     * - Si OK:
     *     - crea/actualiza el usuario local en Room (manteniendo localUserId si ya existía)
     *     - guarda remoteUserId
     * - Devuelve el UserEntity local que se usará en sesión.
     */
    suspend fun loginRemoteAndUpsertLocal(username: String, password: String): Result<UserEntity> {
        // Este es el flujo que habilita multi-dispositivo:
        // - Si el usuario existe en el backend, cualquier dispositivo puede loguear.
        // - Tras loguear remoto, se crea/actualiza la copia local en Room para que el dispositivo quede "autorizado" offline.

        val u = username.trim()
        // Normalizamos username.

        val p = password.trim()
        // Normalizamos password.

        if (u.isBlank() || p.isBlank()) {
            // Validación: obligatorios.
            return Result.failure(Exception("Rellena email y contraseña"))
        }

        return runCatching {
            // runCatching captura excepciones y devuelve Result<T>.
            // Si remote.login falla (HTTP error, network, etc.), el Result será failure.

            val out = remote.login(u, p) // UserOut(id, username)
            // Llamada al backend: si credenciales correctas, devuelve UserOut.
            // out.id = remoteUserId asignado por servidor.

            val remoteId = out.id
            // Guardamos el id remoto (clave para endpoints /users/{userId}/...).

            val existing = dao.getByUsername(u)
            // Buscamos si ya existe este usuario en Room en ESTE dispositivo.

            val localId = existing?.localUserId ?: UUID.randomUUID().toString()
            // Si ya existía localmente, mantenemos el mismo localUserId (PK estable).
            // Si no existía, generamos uno nuevo para Room.

            val now = System.currentTimeMillis()
            // Timestamp para updatedAt y, si hace falta, createdAt.

            val entity = UserEntity(
                localUserId = localId,
                // PK local (estable en este dispositivo).

                username = u,
                // Username/email.

                password = p,
                // Guardamos password local para permitir login offline en este dispositivo.

                createdAt = existing?.createdAt ?: now,
                // Si ya existía, respetamos su createdAt original.
                // Si es nuevo en este dispositivo, createdAt = ahora.

                updatedAt = now,
                // Marcamos la última actualización ahora (acabamos de sincronizar desde remoto).

                remoteUserId = remoteId,
                // Guardamos el remoteUserId real del backend.

                syncStatus = "SYNCED"
                // Marcamos como sincronizado porque ya está vinculado a un usuario remoto válido.
            )

            dao.insert(entity)
            // Upsert en Room (REPLACE). Si existía, lo actualiza; si no, lo crea.

            entity
            // Devolvemos el UserEntity local que la app guardará en sesión (localUserId + remoteUserId).
        }
    }

    suspend fun updatePasswordByUsername(username: String, newPassword: String): Result<Unit> {
        // Actualización de contraseña:
        // - Siempre se actualiza local primero (offline-first).
        // - Luego se intenta actualizar remoto best-effort (sin bloquear).
        // - Si remoto OK, se marca SYNCED; si no, queda PENDING.

        val u = username.trim()
        // Normalizamos email/username.

        val p = newPassword.trim()
        // Normalizamos nueva contraseña.

        if (u.isBlank()) return Result.failure(Exception("Email obligatorio"))
        // Validación: username obligatorio.

        if (p.length < 4) return Result.failure(Exception("Contraseña demasiado corta"))
        // Validación mínima: password >= 4.

        val user = dao.getByUsername(u) ?: return Result.failure(Exception("Usuario no encontrado"))
        // Buscamos usuario localmente. Si no está, no podemos actualizar.

        val updatedLocal = user.copy(
            password = p,
            // Cambiamos password local.

            updatedAt = System.currentTimeMillis(),
            // Actualizamos timestamp.

            syncStatus = "PENDING"
            // Marcamos PENDING porque aún no sabemos si el backend se ha actualizado.
        )

        dao.insert(updatedLocal)
        // Guardamos local SIEMPRE para mantener offline-first.

        val remoteOk = runCatching {
            // Intento remoto best-effort: si falla, no crashea.
            val res = remote.resetPassword(u, p)
            // Llamada al backend a /auth/reset-password.

            (res["ok"] == true) || (res["success"] == true) || (res.values.firstOrNull() == true)
            // Normalización de la respuesta:
            // - acepta "ok" o "success"
            // - si no hay claves conocidas, mira el primer valor booleano.
        }.getOrElse { false }
        // Si hay excepción (network/HTTP), consideramos remoteOk=false.

        if (remoteOk) {
            // Si el backend confirmó el cambio, marcamos el usuario como sincronizado.

            dao.insert(
                updatedLocal.copy(
                    updatedAt = System.currentTimeMillis(),
                    // Marcamos un updatedAt nuevo por el evento de sincronización.

                    syncStatus = "SYNCED"
                    // Ya está sincronizado con el backend.
                )
            )
        }

        return Result.success(Unit)
        // La operación se considera exitosa desde el punto de vista de UX porque local siempre se actualizó.
        // (Aunque remoto pueda quedar pendiente).
    }

    suspend fun ensureRemoteUser(localUserId: String): Result<String> {
        // Función "vinculadora" clave:
        // Objetivo: garantizar que el usuario local (Room) tenga un remoteUserId válido.
        // - Si ya existe remoteUserId => se devuelve tal cual.
        // - Si no existe => intenta:
        //     1) login remoto con credenciales locales
        //     2) si falla, signup remoto
        // Luego guarda remoteUserId en Room y marca SYNCED.

        val local = dao.getByLocalUserId(localUserId)
            ?: return Result.failure(Exception("Sesión local inválida (user no existe)"))
        // Recuperamos el usuario por localUserId.
        // Si no existe, la sesión local está corrupta o desincronizada.

        local.remoteUserId?.let { rid ->
            // Si remoteUserId no es null, lo revisamos.
            if (rid.isNotBlank()) return Result.success(rid)
            // Si es válido (no vacío), ya está vinculado: devolvemos éxito inmediatamente.
        }

        return runCatching {
            // Capturamos excepciones de red/HTTP para devolver Result.failure si algo explota.

            val out = runCatching {
                // Primer intento: login remoto con las credenciales que tenemos guardadas localmente.
                remote.login(local.username, local.password)
            }.getOrElse {
                // Si login falla (usuario no existe en backend / credenciales no válidas / etc.),
                // hacemos signup remoto (creación de usuario en backend).
                remote.signup(local.username, local.password)
            }

            val rid = out.id
            // El id remoto definitivo (remoteUserId) devuelto por backend.

            dao.insert(
                local.copy(
                    remoteUserId = rid,
                    // Guardamos el remoteUserId en Room para futuras llamadas a /users/{id}/...

                    updatedAt = System.currentTimeMillis(),
                    // Actualizamos timestamp por el vínculo remoto.

                    syncStatus = "SYNCED"
                    // Marcamos que ya está sincronizado.
                )
            )

            rid
            // Devolvemos el remoteUserId para usarlo en llamadas al backend.
        }
    }
}