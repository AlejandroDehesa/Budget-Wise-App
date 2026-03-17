package com.dehesa.budgetwise.data.session
// Paquete dedicado a la gestión de sesión (persistencia ligera).
// SessionManager guarda en SharedPreferences los IDs del usuario logueado:
// - localUserId (para Room / datos offline)
// - remoteUserId (para llamadas al backend / multi-dispositivo)

import android.content.Context
// Context se usa para acceder a SharedPreferences.
// IMPORTANTE: normalmente se pasa applicationContext para evitar leaks.

class SessionManager(context: Context) {
    // Clase que encapsula lectura/escritura de SharedPreferences para sesión.
    // No contiene lógica de negocio, solo guarda/recupera valores.

    private val prefs = context.getSharedPreferences("budgetwise_session", Context.MODE_PRIVATE)
    // SharedPreferences con nombre "budgetwise_session".
    // MODE_PRIVATE: solo esta app puede leer/escribir estas preferencias.

    companion object {
        // Keys (claves) usadas dentro de SharedPreferences para guardar cada valor.

        private const val KEY_CURRENT_USER_ID = "current_user_id"              // localUserId
        // Clave para guardar el ID LOCAL del usuario (PK de Room).

        private const val KEY_CURRENT_REMOTE_USER_ID = "current_remote_user_id" // remoteUserId
        // Clave para guardar el ID REMOTO del usuario (id del backend).
    }

    fun setCurrentUserId(localUserId: String) {
        // Guarda el localUserId en SharedPreferences.
        // Se usa cuando el usuario hace login/signup y queremos recordar su sesión offline.
        prefs.edit().putString(KEY_CURRENT_USER_ID, localUserId).apply()
        // apply() escribe en background (asíncrono) y no bloquea el hilo principal.
    }

    fun getCurrentUserId(): String? =
        prefs.getString(KEY_CURRENT_USER_ID, null)
    // Recupera el localUserId guardado.
    // Devuelve null si no existe (no hay sesión).
    // Nota: si existe pero es "", se considerará "no válido" en isLoggedIn().

    fun setCurrentRemoteUserId(remoteUserId: String?) {
        // Guarda el remoteUserId en SharedPreferences.
        // Puede ser null si todavía no está vinculado con backend (offline-only).
        prefs.edit().putString(KEY_CURRENT_REMOTE_USER_ID, remoteUserId).apply()
        // Si remoteUserId es null, putString guarda null (equivalente a "no existe").
    }

    fun getCurrentRemoteUserId(): String? =
        prefs.getString(KEY_CURRENT_REMOTE_USER_ID, null)
    // Recupera el remoteUserId guardado.
    // Devuelve null si aún no se ha vinculado con backend o si se limpió la sesión.

    fun isLoggedIn(): Boolean =
        !getCurrentUserId().isNullOrBlank()
    // Considera "logueado" si existe un localUserId no nulo y no vacío.
    // Ojo: esto define sesión por existencia local (offline-first), no por estado remoto.

    fun clearSession() {
        // Borra TODAS las preferencias de esta sesión (localUserId + remoteUserId).
        // Se usa al hacer logout o si hay que resetear la sesión por seguridad/errores.
        prefs.edit().clear().apply()
    }
}