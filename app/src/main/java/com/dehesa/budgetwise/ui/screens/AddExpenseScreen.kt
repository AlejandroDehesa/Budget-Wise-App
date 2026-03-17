package com.dehesa.budgetwise.ui.screens
// Paquete de pantallas (screens) de la app.
// AddExpenseScreen es la pantalla encargada de crear un GASTO.
// Implementa el flujo offline-first:
// 1) UI inmediata (InMemoryStore)
// 2) Guardado local SIEMPRE (Room)
// 3) Sync remoto best-effort (Railway) usando SIEMPRE remoteUserId

import androidx.compose.foundation.layout.Box
// Contenedor simple para colocar el formulario dentro del padding del Scaffold.

import androidx.compose.foundation.layout.padding
// Modifier.padding para respetar el innerPadding del Scaffold (top bar, etc.).

import androidx.compose.material3.Scaffold
// Estructura Material3 con topBar + content.

import androidx.compose.runtime.Composable
// Anotación Compose.

import androidx.compose.runtime.remember
// remember para conservar instancias entre recomposiciones (repos, session, etc.).

import androidx.compose.runtime.rememberCoroutineScope
// Scope de corrutinas ligado al Composable (para lanzar trabajos async).

import androidx.compose.ui.Modifier
// Modifier para layout.

import androidx.compose.ui.graphics.Color
// Color para el botón.

import androidx.compose.ui.platform.LocalContext
// LocalContext para obtener el Context actual en Compose.

import com.dehesa.budgetwise.data.local.InMemoryStore
// InMemoryStore: lista en memoria usada para UI inmediata (state list).

import com.dehesa.budgetwise.data.model.Transaction
// Modelo de dominio Transaction (lo que maneja UI y repositorio).

import com.dehesa.budgetwise.data.remote.ApiClient
// ApiClient: construye Retrofit/BudgetWiseApi para hablar con el backend.

import com.dehesa.budgetwise.data.remote.RemoteDataSource
// RemoteDataSource: wrapper de llamadas remotas (signup/login/transactions).

import com.dehesa.budgetwise.data.remote.toRemoteIn
// Mapper/extensión que convierte Transaction (modelo) a TransactionIn (DTO para backend).

import com.dehesa.budgetwise.data.repository.RepositoryProvider
// Proveedor de repositorios y SessionManager (service locator).

import com.dehesa.budgetwise.ui.components.AppTopBarBack
// Top bar con botón de volver atrás (Back).

import com.dehesa.budgetwise.ui.components.TransactionForm
// Componente reutilizable del formulario (cantidad/categoría/fecha/notas).

import kotlinx.coroutines.Dispatchers
// Dispatchers.IO para trabajo de base de datos y red fuera del hilo principal.

import kotlinx.coroutines.launch
// launch para ejecutar corrutinas.

import java.util.UUID
// UUID para generar id único de la transacción local.

@Composable
fun AddExpenseScreen(onSaved: () -> Unit) {
    // Pantalla "Añadir gasto".
    // onSaved: callback que se ejecuta cuando se guarda o cuando queremos cerrar la pantalla.

    val context = LocalContext.current
    // Obtenemos el Context (normalmente Activity) para construir repos y session.

    val repo = remember { RepositoryProvider.provideTransactionRepository(context) }
    // Repositorio de transacciones (Room). remember evita recrearlo cada recomposición.

    val userRepo = remember { RepositoryProvider.provideUserRepository(context) }
    // Repositorio de usuarios (Room + remote link). Se usa aquí para obtener remoteUserId.

    val session = remember { RepositoryProvider.provideSessionManager(context) }
    // SessionManager: guarda/lee localUserId y remoteUserId de la sesión actual.

    val api = remember { ApiClient.create() }
    // Instancia Retrofit de BudgetWiseApi.
    // remember evita recreación en recomposición.

    val remote = remember { RemoteDataSource(api) }
    // Data source remoto para upsertTransaction.
    // Se construye con el api anterior.

    val scope = rememberCoroutineScope()
    // Scope para lanzar corrutinas desde la UI (sin bloquear el hilo principal).

    Scaffold(
        topBar = { AppTopBarBack("Añadir Gasto") { onSaved() } }
        // TopBar con botón Back:
        // - Título "Añadir Gasto"
        // - Al pulsar back, ejecuta onSaved() (normalmente vuelve a HOME).
    ) { innerPadding ->
        // innerPadding incluye el espacio ocupado por la TopBar.

        Box(modifier = Modifier.padding(innerPadding)) {
            // Caja que aplica el padding del scaffold al contenido.

            TransactionForm(
                title = "",
                // Aquí no se muestra título dentro del formulario (ya lo muestra la TopBar).

                buttonText = "Guardar Gasto",
                // Texto del botón.

                buttonColor = Color(0xFFC62828),
                // Color rojo (gasto).

                onSave = { amount, category, note, date ->
                    // Callback que TransactionForm invoca tras validar amount y demás campos.
                    // amount: Double
                    // category, note, date: String

                    val localUserId = session.getCurrentUserId().orEmpty()
                    // Leemos el localUserId de la sesión.
                    // orEmpty() convierte null -> "".

                    if (localUserId.isBlank()) {
                        // Si no hay localUserId, significa que no hay sesión válida.
                        // Decisión: salir de la pantalla sin guardar nada.
                        onSaved()
                        return@TransactionForm
                        // return etiquetado: salimos solo del lambda onSave.
                    }

                    val newTransaction = Transaction(
                        id = UUID.randomUUID().toString(),
                        // ID único local de la transacción (UUID string).

                        type = "GASTO",
                        // Tipo fijo para esta pantalla.

                        amount = amount,
                        // Cantidad validada.

                        category = category,
                        // Categoría seleccionada.

                        note = note,
                        // Notas.

                        date = date
                        // Fecha (dd/MM/yyyy).
                    )

                    // 1) UI inmediata
                    InMemoryStore.transactions.add(newTransaction)
                    // Añadimos a la lista en memoria para que el usuario lo vea al instante
                    // (sin esperar a Room o al backend).

                    // 2) Guardar local (Room) + 3) Intentar subir al servidor (best-effort)
                    scope.launch(Dispatchers.IO) {
                        // Lanzamos en IO porque:
                        // - Room (DB) y red (Retrofit) no deben ejecutarse en Main/UI.

                        // Guardado local SIEMPRE
                        repo.insertForUser(newTransaction, localUserId)
                        // Insert en Room asociado a este usuario (scoping por localUserId).
                        // Esto garantiza offline-first: aunque falle la red, la transacción queda guardada.

                        // Subida remota: SIEMPRE usando remoteUserId (nunca localUserId)
                        runCatching {
                            // Best-effort: si falla (sin internet, 500, etc.) NO crashea.

                            val remoteUserId = userRepo.ensureRemoteUser(localUserId).getOrThrow()
                            // Aseguramos que el usuario local esté vinculado con un usuario remoto.
                            // - Si ya tenía remoteUserId, lo devuelve.
                            // - Si no, intenta login remoto y si falla hace signup remoto.
                            // getOrThrow(): si ensureRemoteUser devuelve failure, lanzará excepción y runCatching lo capturará.

                            session.setCurrentRemoteUserId(remoteUserId)
                            // Guardamos remoteUserId en sesión para futuras operaciones remotas (borrar, listar, sync).

                            remote.upsertTransaction(remoteUserId, newTransaction.toRemoteIn())
                            // Subimos la transacción al backend usando SIEMPRE remoteUserId.
                            // newTransaction.toRemoteIn() convierte el modelo local al DTO que espera el server.
                        }
                    }

                    onSaved()
                    // Cerramos la pantalla inmediatamente tras lanzar el guardado async.
                    // UX: el usuario vuelve a HOME sin esperar.
                    // La transacción ya está visible por InMemoryStore y quedará persistida por Room en segundo plano.
                }
            )
        }
    }
}