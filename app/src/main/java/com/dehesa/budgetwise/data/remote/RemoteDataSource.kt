package com.dehesa.budgetwise.data.remote
// Paquete de la capa remota (API). Aquí se encapsulan las llamadas a Retrofit dentro de un
// "data source" para no llamar directamente a BudgetWiseApi desde la UI o repositorios.

import com.dehesa.budgetwise.data.remote.dto.LoginIn
// DTO de entrada para login remoto (/auth/login).

import com.dehesa.budgetwise.data.remote.dto.SignUpIn
// DTO de entrada para signup remoto (/auth/signup) y también para resetPassword en este proyecto.

import com.dehesa.budgetwise.data.remote.dto.TransactionIn
// DTO de entrada para crear/actualizar (upsert) transacciones en el backend.

import com.dehesa.budgetwise.data.remote.dto.TransactionOut
// DTO de salida para transacciones que devuelve el backend.

import com.dehesa.budgetwise.data.remote.dto.UserOut
// DTO de salida para usuario que devuelve el backend (incluye remoteUserId).

import kotlinx.coroutines.Dispatchers
// Dispatchers define hilos/pools para corrutinas (IO, Default, Main, etc.).

import kotlinx.coroutines.withContext
// withContext permite cambiar el dispatcher de una corrutina para ejecutar en otro hilo/pool.

class RemoteDataSource(
    private val api: BudgetWiseApi = ApiClient.create()
    // Dependencia principal: BudgetWiseApi (Retrofit).
    // Por defecto, si no se pasa nada, se crea usando ApiClient.create().
    // Esto permite (en teoría) inyectar un api mock en tests, pero aquí se usa default.
) {
    suspend fun signup(username: String, password: String): UserOut = withContext(Dispatchers.IO) {
        // Crea un usuario en el backend (signup).
        // withContext(Dispatchers.IO) asegura que el trabajo de red ocurre en el pool de IO
        // (no bloquea el hilo principal / UI).

        api.signup(
            SignUpIn(username = username, password = password)
            // Construimos el body JSON con SignUpIn.
        )
        // Devuelve UserOut (incluye id remoto + username).
        // Si el backend devuelve error HTTP, Retrofit lanzará excepción.
    }

    // ✅ AÑADIDO: login remoto
    suspend fun login(username: String, password: String): UserOut = withContext(Dispatchers.IO) {
        // Login en el backend: autentica credenciales contra Railway.

        api.login(
            LoginIn(username = username, password = password)
            // Construimos el body JSON con LoginIn.
        )
        // Devuelve UserOut si todo va bien.
        // Si credenciales incorrectas / usuario no existe, puede lanzar excepción.
    }

    suspend fun resetPassword(username: String, password: String): Map<String, Boolean> = withContext(Dispatchers.IO) {
        // Reset de contraseña en el backend.
        // En este proyecto se reutiliza SignUpIn como body (username + password).

        api.resetPassword(
            SignUpIn(username = username, password = password)
            // Body del reset: usuario + nueva contraseña (según lógica del backend).
        )
        // Devuelve un map típico: { "ok": true } o { "success": true } u otra clave booleana.
    }

    suspend fun fetchTransactions(userId: String): List<TransactionOut> = withContext(Dispatchers.IO) {
        // Obtiene del backend todas las transacciones asociadas a un usuario remoto.

        api.listTransactions(userId)
        // userId debe ser el remoteUserId (id asignado por backend).
        // Devuelve lista de TransactionOut (JSON -> Kotlin).
    }

    suspend fun upsertTransaction(userId: String, body: TransactionIn): TransactionOut = withContext(Dispatchers.IO) {
        // Crea o actualiza una transacción en el backend.
        // "Upsert" significa: si existe (por id), actualiza; si no existe, crea.

        api.upsertTransaction(userId, body)
        // userId: remoteUserId.
        // body: TransactionIn con datos de la transacción en formato servidor.
        // Devuelve TransactionOut (lo que queda guardado en el backend).
    }

    suspend fun deleteTransaction(userId: String, txId: String): Boolean = withContext(Dispatchers.IO) {
        // Borra una transacción concreta del backend.
        // Devuelve Boolean "normalizado", interpretando el Map<String, Boolean> que devuelve el server.

        val res = api.deleteTransaction(userId, txId)
        // Llamada real al endpoint DELETE.
        // res suele ser un map tipo: { "ok": true } o { "success": true }.

        res["ok"] == true || res["success"] == true || res.values.firstOrNull() == true
        // Normalización del resultado:
        // - Si viene clave "ok" y es true -> éxito
        // - Si viene clave "success" y es true -> éxito
        // - Si no conocemos la clave, miramos el primer booleano del map -> si true, éxito
        //
        // Esto hace el cliente más robusto ante diferencias pequeñas en la respuesta del backend.
    }
}