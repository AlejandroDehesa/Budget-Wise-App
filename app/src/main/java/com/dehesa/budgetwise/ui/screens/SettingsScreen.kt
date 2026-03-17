package com.dehesa.budgetwise.ui.screens
// Paquete de pantallas (screens).
// SettingsScreen es la pantalla de ajustes con dos bloques principales:
// 1) Cuenta:
//    - Muestra SOLO el username/email (no IDs) leyendo desde Room por localUserId.
//    - Permite cerrar sesión: limpia SharedPreferences (SessionManager) + limpia InMemoryStore.
// 2) Datos:
//    - Reset movimientos: borra transacciones del usuario en Room + limpia InMemoryStore.
//    - Cargar datos demo: genera transacciones de ejemplo, las mete en memoria y las persiste en Room.
// Importante: aquí NO se hace sync remoto; es pantalla de control local y UX.

import androidx.compose.foundation.layout.*
// Layouts: Column, Row, Spacer, padding, fillMaxSize, etc.

import androidx.compose.material3.*
// Material3: Scaffold, Card, Button, OutlinedButton, Text, Snackbar, etc.

import androidx.compose.runtime.Composable
// Composable annotation.

import androidx.compose.runtime.LaunchedEffect
// Side-effect para cargar username desde Room cuando cambia localUserId.

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
// Estado Compose: username, etc.

import androidx.compose.ui.Modifier
// Modifiers.

import androidx.compose.ui.graphics.Color
// Colores.

import androidx.compose.ui.platform.LocalContext
// Context para repos y session.

import androidx.compose.ui.unit.dp
// dp.

import com.dehesa.budgetwise.data.local.InMemoryStore
// Store en memoria (lista de transacciones para UI inmediata).

import com.dehesa.budgetwise.data.model.Transaction
// Modelo de dominio para transacción.

import com.dehesa.budgetwise.data.repository.RepositoryProvider
// Proveedor de TransactionRepository, UserRepository y SessionManager.

import com.dehesa.budgetwise.ui.components.AppTopBarBack
// Top bar con botón back.

import kotlinx.coroutines.Dispatchers
// Dispatchers.IO para operaciones de base de datos.

import kotlinx.coroutines.launch
// Corrutinas.

import java.time.LocalDate
// Para generar fechas de demo.

import java.time.format.DateTimeFormatter
// Para formatear fechas dd/MM/yyyy en demo data.

import java.util.UUID
// Para IDs aleatorios en demo data.

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    // Callback para volver.

    onLogout: () -> Unit
    // Callback al cerrar sesión (normalmente navegar a LOGIN).
) {
    val context = LocalContext.current
    // Context actual.

    val scope = rememberCoroutineScope()
    // Scope de corrutinas para IO y snackbars.

    val repo = remember { RepositoryProvider.provideTransactionRepository(context) }
    // Repo de transacciones (Room) para borrar/insertar por usuario.

    val session = remember { RepositoryProvider.provideSessionManager(context) }
    // SessionManager: localUserId y remoteUserId en SharedPreferences.

    // ✅ NUEVO (solo lectura UI): para obtener el username/email
    val userRepo = remember { RepositoryProvider.provideUserRepository(context) }
    // Repo de usuarios (Room + remoto) usado aquí solo en modo lectura:
    // getUserByLocalUserId() para sacar username.

    val snackbarHostState = remember { SnackbarHostState() }
    // Estado del Snackbar para mostrar mensajes.

    val gastoColor = Color(0xFFC62828)
    // Rojo para acciones "peligrosas" (cerrar sesión).

    val ingresoColor = Color(0xFF2E7D32)
    // Verde para acción "positiva" (cargar demo).

    fun seedDemoData(): List<Transaction> {
        // Genera un conjunto de transacciones de ejemplo (demo data)
        // con fechas relativas a hoy (hoy, hace 1 día, hace 2 días...).

        val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        // Formato usado en toda la app para date.

        val today = LocalDate.now()
        // Fecha actual.

        fun d(daysAgo: Long) = today.minusDays(daysAgo).format(fmt)
        // Helper: fecha con X días de antigüedad -> string dd/MM/yyyy.

        return listOf(
            Transaction(UUID.randomUUID().toString(), "INGRESO", 1500.0, "Salario", "Nómina", d(2)),
            // Ingreso tipo nómina hace 2 días.

            Transaction(UUID.randomUUID().toString(), "GASTO", 42.5, "Alimentación", "Compra semanal", d(1)),
            // Gasto de alimentación hace 1 día.

            Transaction(UUID.randomUUID().toString(), "GASTO", 18.0, "Transporte", "Gasolina", d(3)),
            // Transporte hace 3 días.

            Transaction(UUID.randomUUID().toString(), "GASTO", 29.9, "Ocio", "Streaming", d(5)),
            // Ocio hace 5 días.

            Transaction(UUID.randomUUID().toString(), "GASTO", 12.2, "Hogar", "Limpieza", d(6)),
            // Hogar hace 6 días.

            Transaction(UUID.randomUUID().toString(), "INGRESO", 60.0, "General", "Reembolso", d(7)),
            // Ingreso reembolso hace 7 días.

            Transaction(UUID.randomUUID().toString(), "GASTO", 7.8, "Alimentación", "Café", d(0)),
            // Gasto hoy.

            Transaction(UUID.randomUUID().toString(), "GASTO", 95.0, "General", "Regalo", d(10))
            // Gasto hace 10 días.
        )
    }

    // ✅ NUEVO: cargar el usuario (email) para mostrarlo en Ajustes
    val localUserId = session.getCurrentUserId().orEmpty()
    // Recupera el localUserId actual desde SessionManager.
    // orEmpty() evita null y deja "" si no hay sesión.

    var username by remember { mutableStateOf<String?>(null) }
    // Estado UI para mostrar "Usuario: X".
    // Se rellena consultando Room.

    LaunchedEffect(localUserId) {
        // Side-effect que corre cuando cambia localUserId (sesión).
        // - Si no hay sesión, username = null.
        // - Si hay sesión, lee el usuario en Room y extrae username/email.

        username =
            if (localUserId.isBlank()) null
            else userRepo.getUserByLocalUserId(localUserId)?.username
        // getUserByLocalUserId() es “solo lectura UI” en UserRepository,
        // y usa UserDao.getByLocalUserId().
    }

    Scaffold(
        topBar = { AppTopBarBack("Ajustes") { onBack() } },
        // TopBar con botón back.

        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        // Host de snackbars.
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .padding(innerPadding)
                // Respeta el scaffold.

                .padding(16.dp)
                // Padding general.

                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
            // Separación vertical uniforme.
        ) {

            Text("Cuenta", style = MaterialTheme.typography.titleMedium)
            // Sección Cuenta.

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // ✅ SOLO USUARIO (sin IDs)
                    Text(
                        text = "Usuario: ${username ?: "No"}",
                        color = Color.Gray
                    )
                    // Se muestra el username/email recuperado de Room.
                    // Si username es null: muestra "No" (indicando no disponible).

                    Button(
                        onClick = {
                            // Cerrar sesión:
                            // 1) limpia prefs (localUserId y remoteUserId)
                            // 2) limpia lista en memoria (UI)
                            // 3) ejecuta onLogout() para navegar a LOGIN

                            session.clearSession()
                            // Borra toda la sesión (SharedPreferences).

                            InMemoryStore.transactions.clear()
                            // Limpia transacciones en memoria.

                            onLogout()
                            // Navega (desde AppNav) a LOGIN.
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = gastoColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cerrar sesión")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            // Separación visual entre secciones.

            Text("Datos", style = MaterialTheme.typography.titleMedium)
            // Sección Datos.

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    OutlinedButton(
                        onClick = {
                            // Reset movimientos:
                            // - Borra en Room las transacciones del usuario actual.
                            // - Limpia la lista en memoria.
                            // - Muestra snackbar.

                            scope.launch(Dispatchers.IO) {
                                // Operación IO (Room).

                                repo.deleteAllByUser(session.getCurrentUserId().orEmpty())
                                // Borra todas las transacciones asociadas al localUserId.
                                // Nota: aquí se vuelve a leer userId desde sesión.
                            }

                            InMemoryStore.transactions.clear()
                            // Limpia la UI inmediata.

                            scope.launch {
                                // Snackbar en hilo principal.

                                snackbarHostState.showSnackbar(
                                    message = "Movimientos eliminados",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset movimientos")
                    }

                    Button(
                        onClick = {
                            // Cargar datos demo:
                            // - Genera lista demo.
                            // - La coloca en memoria (UI inmediata).
                            // - Persiste en Room:
                            //     - borra antes las del usuario
                            //     - inserta cada transacción demo

                            val demo = seedDemoData()
                            // Lista demo.

                            InMemoryStore.transactions.clear()
                            InMemoryStore.transactions.addAll(demo)
                            // UI inmediata.

                            val userId = session.getCurrentUserId().orEmpty()
                            // localUserId de sesión.

                            scope.launch(Dispatchers.IO) {
                                // Persistencia en Room.

                                if (userId.isNotBlank()) {
                                    // Solo si hay sesión válida.

                                    repo.deleteAllByUser(userId)
                                    // Limpia DB para ese usuario.

                                    demo.forEach { repo.insertForUser(it, userId) }
                                    // Inserta cada demo tx asociada al userId.
                                }
                            }

                            scope.launch {
                                // Snackbar en main.

                                snackbarHostState.showSnackbar(
                                    message = "Datos demo cargados",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ingresoColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cargar datos demo")
                    }
                }
            }
        }
    }
}