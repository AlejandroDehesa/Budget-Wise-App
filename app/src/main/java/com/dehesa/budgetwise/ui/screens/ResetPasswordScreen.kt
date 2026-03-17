package com.dehesa.budgetwise.ui.screens
// Paquete de pantallas (screens).
// ResetPasswordScreen implementa un “reset” offline-first (con best-effort remoto):
// - Primero comprueba si existe una cuenta LOCAL en este dispositivo (Room).
// - Si existe, permite definir nueva contraseña (doble campo).
// - Actualiza SIEMPRE la contraseña en local (Room) y luego intenta actualizar en remoto (best-effort)
//   vía userRepo.updatePasswordByUsername().
// - Importante: al finalizar, hace session.setCurrentRemoteUserId(null) para evitar inconsistencias
//   si el backend no soporta realmente el reset o si no está sincronizado.

import androidx.compose.foundation.layout.*
// Layouts: Column, Row, Spacer, padding, fillMaxSize, etc.

import androidx.compose.material.icons.Icons
// Contenedor de iconos.

import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
// Iconos para email y password.

import androidx.compose.material3.*
// Material3: Scaffold, OutlinedTextField, Button, Card, Text, etc.

import androidx.compose.runtime.*
// Compose state: remember, mutableStateOf, by, etc.

import androidx.compose.ui.Modifier
// Modifiers.

import androidx.compose.ui.platform.LocalContext
// Context para construir repos y session.

import androidx.compose.ui.text.input.PasswordVisualTransformation
// Ocultar contraseña con puntos.

import androidx.compose.ui.text.input.VisualTransformation
// Transformación visual genérica (None para mostrar texto).

import androidx.compose.ui.unit.dp
// dp.

import com.dehesa.budgetwise.data.repository.RepositoryProvider
// Proveedor de repositorios y SessionManager.

import com.dehesa.budgetwise.ui.components.AppTopBarBack
// TopBar con botón back.

import com.dehesa.budgetwise.ui.theme.BudgetBlue
// Color corporativo.

import kotlinx.coroutines.launch
// Corrutinas (operaciones async).

@Composable
fun ResetPasswordScreen(
    onBack: () -> Unit
    // Callback para volver (normalmente a LoginScreen).
) {
    val context = LocalContext.current
    // Context actual.

    val userRepo = remember { RepositoryProvider.provideUserRepository(context) }
    // UserRepository: contiene existsByUsername y updatePasswordByUsername.

    val session = remember { RepositoryProvider.provideSessionManager(context) }
    // SessionManager: para limpiar remoteUserId tras reset.

    val scope = rememberCoroutineScope()
    // Scope de corrutinas.

    var email by remember { mutableStateOf("") }
    // Email que el usuario introduce (identificador).

    var newPass by remember { mutableStateOf("") }
    // Nueva contraseña (campo 1).

    var newPass2 by remember { mutableStateOf("") }
    // Repetición de contraseña (campo 2).

    var found by remember { mutableStateOf(false) }
    // Indica si existe una cuenta LOCAL en este dispositivo con ese email.
    // Si found=true, se muestran los campos de nueva contraseña.

    var loading by remember { mutableStateOf(false) }
    // Controla estado de carga: deshabilita inputs y muestra progress.

    var message by remember { mutableStateOf<String?>(null) }
    // Mensaje informativo (éxito, instrucciones).

    var error by remember { mutableStateOf<String?>(null) }
    // Mensaje de error.

    var showPass by remember { mutableStateOf(false) }
    // Mostrar/ocultar password 1.

    var showPass2 by remember { mutableStateOf(false) }
    // Mostrar/ocultar password 2.

    Scaffold(
        topBar = { AppTopBarBack("Restablecer contraseña") { onBack() } }
        // TopBar con título y botón volver.
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .padding(innerPadding)
                // Respeta padding del Scaffold.

                .padding(16.dp)
                // Padding general.

                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
            // Separación vertical fija entre elementos.
        ) {
            Text("Olvidé mi contraseña", style = MaterialTheme.typography.headlineSmall)
            // Título principal.

            Text(
                "Si tu cuenta existe en este dispositivo, podrás crear una nueva contraseña.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Texto explicativo: recalca la limitación “en este dispositivo” (modo local).

            OutlinedTextField(
                value = email,
                onValueChange = {
                    // Cada vez que cambia el email:
                    email = it

                    found = false
                    // Resetea estado found -> se oculta la parte de nueva contraseña hasta comprobar.

                    newPass = ""
                    newPass2 = ""
                    // Limpia los campos de contraseña.

                    error = null
                    message = null
                    // Limpia mensajes para evitar confusión.
                },
                label = { Text("Email") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !loading
                // No permitir editar si loading=true.
            )

            Button(
                onClick = {
                    // Botón “Continuar”: comprueba si el usuario existe en local.

                    val e = email.trim()
                    // Normaliza email.

                    if (e.isBlank()) {
                        // Validación: email obligatorio.
                        error = "Introduce un email"
                        return@Button
                    }

                    loading = true
                    // Bloquea UI.

                    scope.launch {
                        val exists = userRepo.existsByUsername(e)
                        // Consulta a Room (UserDao.exists) envuelta en repo.

                        loading = false
                        // Termina carga.

                        found = exists
                        // Si existe, habilita la sección de nueva contraseña.

                        if (!exists) {
                            error = "No existe una cuenta con ese email en este dispositivo"
                            message = null
                            // Explica el caso: no hay usuario local en Room (en este móvil).
                        } else {
                            message = "Cuenta encontrada. Define una nueva contraseña."
                            error = null
                            // Si existe: guía al usuario al siguiente paso.
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = BudgetBlue),
                enabled = !loading
                // Deshabilitado si loading=true.
            ) {
                if (loading) {
                    // Estado “comprobando”.
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Comprobando…")
                } else {
                    Text("Continuar")
                }
            }

            if (message != null) {
                // Card informativa (success/neutral).
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Text(
                        message!!,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (error != null) {
                // Card de error.
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        error!!,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            if (found) {
                // Solo si se encontró la cuenta local:
                // mostramos los campos para definir la nueva contraseña y confirmar.

                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; error = null; message = null },
                    // Actualiza newPass y limpia mensajes al escribir.

                    label = { Text("Nueva contraseña") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    trailingIcon = {
                        // Botón mostrar/ocultar.
                        TextButton(onClick = { showPass = !showPass }) {
                            Text(if (showPass) "Ocultar" else "Mostrar")
                        }
                    },
                    visualTransformation =
                        if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    // Ocultar o mostrar.

                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !loading
                )

                OutlinedTextField(
                    value = newPass2,
                    onValueChange = { newPass2 = it; error = null; message = null },
                    // Actualiza newPass2 y limpia mensajes.

                    label = { Text("Repetir contraseña") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    trailingIcon = {
                        TextButton(onClick = { showPass2 = !showPass2 }) {
                            Text(if (showPass2) "Ocultar" else "Mostrar")
                        }
                    },
                    visualTransformation =
                        if (showPass2) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !loading
                )

                Button(
                    onClick = {
                        // Botón “Actualizar contraseña”: valida y guarda.

                        val e = email.trim()
                        // Email objetivo.

                        when {
                            newPass.length < 4 -> error = "Contraseña demasiado corta"
                            // Validación mínima: 4 chars.

                            newPass != newPass2 -> error = "Las contraseñas no coinciden"
                            // Confirmación.

                            else -> {
                                // Si validaciones OK:
                                loading = true

                                scope.launch {
                                    val result = userRepo.updatePasswordByUsername(e, newPass)
                                    // updatePasswordByUsername:
                                    // - actualiza local SIEMPRE (Room) -> syncStatus PENDING
                                    // - intenta remote.resetPassword(...) best-effort
                                    // - si ok remoto -> marca SYNCED

                                    loading = false

                                    result
                                        .onSuccess {
                                            // ✅ CLAVE: evitamos que al volver al login intente “login remoto + signup”
                                            // mientras el backend NO soporte reset real.
                                            session.setCurrentRemoteUserId(null)
                                            // Limpia remoteUserId para forzar relink/login correcto.
                                            // Esto evita inconsistencias si el backend no se actualiza realmente.

                                            message = "Contraseña actualizada. Vuelve al login e inicia sesión."
                                            error = null
                                            // Feedback al usuario.

                                            // Te devuelve al login directamente (más claro)
                                            onBack()
                                            // Volvemos atrás (normalmente a Login).
                                        }
                                        .onFailure { ex ->
                                            // Si falla:
                                            error = ex.message ?: "No se pudo actualizar la contraseña"
                                            message = null
                                        }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = BudgetBlue),
                    enabled = !loading
                ) {
                    if (loading) {
                        // Estado “actualizando”.
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Actualizando…")
                    } else {
                        Text("Actualizar contraseña")
                    }
                }
            }
        }
    }
}