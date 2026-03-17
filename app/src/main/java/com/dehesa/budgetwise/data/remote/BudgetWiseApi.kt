package com.dehesa.budgetwise.data.remote
// Paquete de la capa remota. Esta interfaz define el "contrato" HTTP con el backend.
// Retrofit la implementa automáticamente para que puedas llamar a métodos Kotlin
// como si fueran funciones normales, pero en realidad hacen requests REST.

import com.dehesa.budgetwise.data.remote.dto.LoginIn
// DTO de entrada para /auth/login (lo que enviamos en el body al hacer login).

import com.dehesa.budgetwise.data.remote.dto.SignUpIn
// DTO de entrada para /auth/signup y también se reutiliza para resetPassword en este proyecto.

import com.dehesa.budgetwise.data.remote.dto.TransactionIn
// DTO de entrada para crear/actualizar (upsert) una transacción en el servidor.

import com.dehesa.budgetwise.data.remote.dto.TransactionOut
// DTO de salida que devuelve el servidor cuando listamos o creamos/actualizamos transacciones.

import com.dehesa.budgetwise.data.remote.dto.UserOut
// DTO de salida que devuelve el servidor tras login/signup.
// Importante: aquí viene el "id" del usuario remoto (remoteUserId).

import retrofit2.http.Body
// Anotación Retrofit: indica que el parámetro va en el cuerpo (JSON) de la request.

import retrofit2.http.DELETE
// Anotación Retrofit: indica que el método HTTP es DELETE.

import retrofit2.http.GET
// Anotación Retrofit: indica que el método HTTP es GET.

import retrofit2.http.POST
// Anotación Retrofit: indica que el método HTTP es POST.

import retrofit2.http.Path
// Anotación Retrofit: indica que el parámetro se inserta en la URL como {placeholder}.

interface BudgetWiseApi {
    // Interfaz que representa todos los endpoints REST del backend BudgetWise.
    // Cada función:
    // - tiene una anotación (@GET/@POST/@DELETE...)
    // - define path y parámetros (Path/Body)
    // - devuelve un tipo Kotlin que Retrofit/Gson convierte automáticamente desde JSON.
    //
    // Todas son "suspend" para ejecutarse en corrutinas sin bloquear UI.

    // -------- AUTH --------
    // Endpoints de autenticación: signup, login y reset de contraseña.

    @POST("/auth/signup")
    // POST a /auth/signup.
    // Se usa para registrar usuario en el backend.
    suspend fun signup(@Body body: SignUpIn): UserOut
    // @Body body: se envía como JSON (por ejemplo username/password).
    // Devuelve UserOut (incluye id remoto + username, según el backend).

    @POST("/auth/login")
    // POST a /auth/login.
    // Se usa para autenticar un usuario existente en el backend.
    suspend fun login(@Body body: LoginIn): UserOut
    // Devuelve UserOut si credenciales correctas.
    // Si el backend responde error (401/404), Retrofit lanza excepción.

    @POST("/auth/reset-password")
    // POST a /auth/reset-password.
    // En este proyecto, el body usa SignUpIn (probablemente username + newPassword o similar).
    suspend fun resetPassword(@Body body: SignUpIn): Map<String, Boolean>
    // Devuelve un Map<String, Boolean>, típico para respuestas tipo:
    // { "ok": true } o { "success": true }.
    // (El repositorio suele interpretar esas claves.)

    // -------- TRANSACTIONS --------
    // Endpoints para listar, crear/actualizar (upsert) y borrar transacciones por usuario.

    @GET("/users/{userId}/transactions")
    // GET a /users/{userId}/transactions.
    // Lista todas las transacciones asociadas a un usuario en el backend.
    suspend fun listTransactions(@Path("userId") userId: String): List<TransactionOut>
    // @Path userId: se incrusta en la URL. Aquí debe ir el remoteUserId (no el localUserId).
    // Devuelve una lista de TransactionOut (JSON -> Kotlin automáticamente).

    @POST("/users/{userId}/transactions")
    // POST a /users/{userId}/transactions.
    // En tu backend se usa como "upsert": si la transacción existe, la actualiza; si no, la crea.
    suspend fun upsertTransaction(
        @Path("userId") userId: String,
        // userId debe ser el remoteUserId del backend (clave para no mezclar IDs).

        @Body body: TransactionIn
        // body contiene los datos de la transacción (id, amount, type, etc.) en formato servidor.
    ): TransactionOut
    // Devuelve la transacción tal como queda guardada en el server (TransactionOut).

    @DELETE("/users/{userId}/transactions/{txId}")
    // DELETE a /users/{userId}/transactions/{txId}.
    // Borra una transacción concreta del usuario en el backend.
    suspend fun deleteTransaction(
        @Path("userId") userId: String,
        // userId: remoteUserId en server.

        @Path("txId") txId: String
        // txId: id de la transacción a borrar (UUID/string) en server.
    ): Map<String, Boolean>
    // Devuelve un Map<String, Boolean>, típico:
    // { "ok": true } o { "success": true } según implementación del backend.
}