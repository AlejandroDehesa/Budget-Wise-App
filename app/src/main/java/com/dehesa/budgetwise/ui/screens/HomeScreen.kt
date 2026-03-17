package com.dehesa.budgetwise.ui.screens
// Paquete de pantallas (screens).
// HomeScreen es la pantalla principal:
// - Muestra saldo, resumen, filtros y lista de movimientos.
// - Offline-first real: carga SIEMPRE desde Room al entrar.
// - Sync remoto best-effort (Railway) usando SIEMPRE remoteUserId (nunca localUserId).
// - Incluye borrado con confirmación + Snackbar con DESHACER (undo).

import androidx.compose.foundation.background
// background() para pintar barras/progress visuales (por ejemplo, las barras de categorías).

import androidx.compose.foundation.layout.*
// Layouts (Column/Row/Box/Spacer) y modifiers (fillMaxSize, padding, etc.).

import androidx.compose.foundation.lazy.LazyColumn
// Lista perezosa (renderiza solo lo visible).

import androidx.compose.foundation.lazy.items
// Helper para iterar elementos en LazyColumn.

import androidx.compose.material.icons.Icons
// Contenedor de iconos Material.

import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
// Iconos usados: Close (limpiar filtro), Delete (borrar tx), Refresh (sync/refresh).

import androidx.compose.material3.*
// Componentes Material3: Scaffold, Card, Text, Button, SnackbarHost, FilterChip, etc.

import androidx.compose.runtime.*
// Estado Compose: remember, mutableStateOf, LaunchedEffect, etc.

import androidx.compose.ui.Alignment
// Alineaciones (CenterHorizontally, CenterVertically, etc.).

import androidx.compose.ui.Modifier
// Modifiers de Compose.

import androidx.compose.ui.graphics.Color
// Color (texto, iconos, barras).

import androidx.compose.ui.platform.LocalContext
// Context para construir repositorios y session manager.

import androidx.compose.ui.unit.dp
// Unidades dp.

import com.dehesa.budgetwise.data.local.InMemoryStore
// InMemoryStore: lista en memoria (state list) para UI inmediata.

import com.dehesa.budgetwise.data.model.Transaction
// Modelo de dominio Transaction (id, type, amount, category, note, date).

import com.dehesa.budgetwise.data.remote.RemoteDataSource
// Data source remoto (Retrofit encapsulado) para fetch/upsert/delete.

import com.dehesa.budgetwise.data.remote.toModel
// Mapper DTO->modelo: TransactionOut -> Transaction.

import com.dehesa.budgetwise.data.remote.toRemoteIn
// Mapper modelo->DTO: Transaction -> TransactionIn.

import com.dehesa.budgetwise.data.repository.RepositoryProvider
// Service locator: repositorios Room + session.

import com.dehesa.budgetwise.ui.components.AppTopBar
// TopBar personalizada con menú bottom sheet (refresh, add, reports, settings).

import com.dehesa.budgetwise.ui.theme.BudgetBlue
// Color corporativo del proyecto.

import kotlinx.coroutines.Dispatchers
// Dispatchers.IO para DB y red.

import kotlinx.coroutines.launch
// launch para corrutinas.

import kotlinx.coroutines.withContext
// withContext para cambiar a IO desde corrutinas de UI.

import java.text.NumberFormat
// Formateo moneda.

import java.time.LocalDate
// Fechas (para filtros hoy/7d/30d y “Hoy/Ayer”).

import java.time.format.DateTimeFormatter
// Formato de fechas dd/MM/yyyy.

import java.util.Locale
// Locale ES para moneda.

@Composable
fun HomeScreen(
    onAddExpense: () -> Unit,
    // Callback para navegar a pantalla de añadir gasto.

    onAddIncome: () -> Unit,
    // Callback para navegar a pantalla de añadir ingreso.

    onReports: () -> Unit,
    // Callback para navegar a reportes.

    onSettings: () -> Unit
    // Callback para navegar a ajustes.
) {
    val context = LocalContext.current
    // Context actual (Activity) para construir repositorios y sesión.

    val scope = rememberCoroutineScope()
    // Scope de corrutinas asociado a este Composable (para jobs async sin bloquear UI).

    val repo = remember { RepositoryProvider.provideTransactionRepository(context) }
    // Repositorio de transacciones (Room). remember evita recrearlo en recomposición.

    val session = remember { RepositoryProvider.provideSessionManager(context) }
    // SessionManager: guarda localUserId y remoteUserId en SharedPreferences.

    val userRepo = remember { RepositoryProvider.provideUserRepository(context) } // ✅ NUEVO
    // UserRepository: necesario para asegurar remoteUserId real (ensureRemoteUser).

    val snackbarHostState = remember { SnackbarHostState() }
    // Estado del snackbar para mostrar mensajes (sync ok/fail, filtro limpiado, etc.).

    val showDeleteDialog = remember { mutableStateOf(false) }
    // Controla si se muestra el diálogo de confirmación de borrado.

    val pendingDelete = remember { mutableStateOf<Transaction?>(null) }
    // Guarda la transacción “pendiente de borrar” cuando el usuario pulsa el icono delete.

    val transactions = InMemoryStore.transactions
    // Lista observable de transacciones para la UI (state list).
    // Se rellena desde Room al entrar y se actualiza en operaciones (add/delete/undo/sync).

    // ✅ Remote
    val remote = remember { RemoteDataSource() }
    // Data source remoto (Retrofit).
    // Se usa para fetchTransactions / upsertTransaction / deleteTransaction.

    val selectedFilter = remember { mutableStateOf("TODO") }
    // Filtro actual de la lista:
    // - "HOY"  -> hoy
    // - "7D"   -> últimos 7 días
    // - "30D"  -> últimos 30 días
    // - "TODO" -> sin filtro

    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "ES"))
    // Formatter de moneda en español (€, separadores ES).

    val gastoColor = Color(0xFFC62828)
    // Color rojo para gastos.

    val ingresoColor = Color(0xFF2E7D32)
    // Color verde para ingresos.

    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    // Formato esperado/guardado en Transaction.date.

    val today = LocalDate.now()
    // Fecha de hoy (LocalDate) para filtros y etiquetas “Hoy/Ayer”.

    // ✅ NUEVO: asegura que usamos remoteUserId REAL (UserOut.id) y lo guarda en sesión.
    suspend fun ensureRemoteLinkedOrNull(localUserId: String): String? {
        // Objetivo:
        // 1) Si ya tenemos remoteUserId en prefs, usarlo.
        // 2) Si no, intentar link best-effort (login o signup remoto) usando credenciales locales.
        // 3) Guardar en sesión si se obtiene.
        // 4) Devolver null si no se puede (modo local).

        // 1) si ya está en prefs, usarlo
        val cached = session.getCurrentRemoteUserId()
        // Leemos remoteUserId guardado en SharedPreferences.

        if (!cached.isNullOrBlank()) return cached
        // Si existe y no está vacío, ya está vinculado. Devolvemos directamente.

        // 2) best-effort: login remoto o signup remoto usando credenciales locales guardadas
        return userRepo.ensureRemoteUser(localUserId)
            // ensureRemoteUser devuelve Result<String> (remoteUserId).

            .onSuccess { rid ->
                // Si se obtiene remoteUserId correctamente:
                session.setCurrentRemoteUserId(rid)
                // Lo guardamos en sesión para próximas operaciones remotas.
            }
            .getOrNull()
        // Convertimos Result a nullable:
        // - success -> devuelve rid
        // - failure -> devuelve null (sin crashear la UI)
    }

    fun reloadFromRoom() {
        // Recarga estrictamente desde Room (por usuario).
        // Offline-first: es la fuente de verdad persistente.
        val localUserId = session.getCurrentUserId().orEmpty()
        // localUserId (PK local).

        if (localUserId.isBlank()) return
        // Si no hay sesión, no hacemos nada.

        scope.launch {
            // Corrutina en el scope de UI.
            val listFromDb = withContext(Dispatchers.IO) { repo.getAllByUser(localUserId) }
            // Leemos desde Room en hilo IO.

            InMemoryStore.transactions.clear()
            // Limpiamos lista en memoria.

            InMemoryStore.transactions.addAll(listFromDb)
            // Cargamos lo leído de Room a la lista observable (UI se actualiza).
        }
    }

    /**
     * ✅ Offline-first REAL:
     * - Siempre se puede usar Room.
     * - Sync remoto SOLO si existe remoteUserId (y si no existe, intentamos link best-effort).
     * - No crashea si falla backend / no hay internet.
     */
    fun syncFromServerThenReload() {
        // Función principal de sincronización:
        // 0) Pintar primero lo local (Room) para UX inmediata.
        // 1) Conseguir remoteUserId (best-effort).
        // 2) Si no hay remoteUserId, modo local (mensaje snack).
        // 3) Si hay remoteUserId:
        //    - PUSH: local -> server (upsert)
        //    - PULL: server -> local (reemplaza local por remoto)
        // 4) Si falla, fallback a local sin romper nada.

        val localUserId = session.getCurrentUserId().orEmpty()
        // ID local de sesión.

        if (localUserId.isBlank()) return
        // Si no hay sesión, no sincronizamos.

        scope.launch {
            // Corrutina en el scope.

            // 0) Cargar local primero (offline-first)
            val localList = withContext(Dispatchers.IO) { repo.getAllByUser(localUserId) }
            // Leemos desde Room la lista actual local.

            InMemoryStore.transactions.clear()
            // Limpiamos UI.

            InMemoryStore.transactions.addAll(localList)
            // Pintamos inmediatamente los datos locales.

            // 1) Conseguir remoteUserId REAL (best-effort)
            val remoteUserId = try {
                ensureRemoteLinkedOrNull(localUserId)
                // Intenta recuperar/crear vínculo remoto (no debería crashear).
            } catch (_: Exception) {
                null
                // Si algo inesperado explota, lo convertimos a null (modo local).
            }

            if (remoteUserId.isNullOrBlank()) {
                // Sin remoteUserId: no hay sync con servidor.
                snackbarHostState.showSnackbar(
                    message = "Modo local: sin vincular a servidor",
                    duration = SnackbarDuration.Short
                )
                return@launch
                // Salimos del sync sin tocar nada más.
            }

            // 2) Sync real (best-effort) usando remoteUserId REAL
            try {
                // Envolvemos en try/catch: si falla red/backend, caemos a fallback local.

                // --- PUSH (local -> server) ---
                val localNow = withContext(Dispatchers.IO) { repo.getAllByUser(localUserId) }
                // Releemos local (por si cambió desde que pintamos la UI).

                withContext(Dispatchers.IO) {
                    // En IO porque vamos a llamar red repetidamente.
                    localNow.forEach { tx ->
                        runCatching { remote.upsertTransaction(remoteUserId, tx.toRemoteIn()) }
                        // Best-effort por transacción: si una falla, no rompe el loop.
                        // toRemoteIn convierte Transaction -> TransactionIn (DTO).
                    }
                }

                // --- PULL (server -> local) ---
                val remoteList = withContext(Dispatchers.IO) {
                    remote.fetchTransactions(remoteUserId).map { it.toModel() }
                    // fetchTransactions devuelve DTOs (TransactionOut).
                    // toModel convierte TransactionOut -> Transaction (modelo local).
                }

                withContext(Dispatchers.IO) {
                    repo.deleteAllByUser(localUserId)
                    // Estrategia simple: “reemplazo completo” local por lo remoto.

                    remoteList.forEach { tx -> repo.insertForUser(tx, localUserId) }
                    // Insertamos cada transacción remota en Room asociada al usuario local.
                }

                InMemoryStore.transactions.clear()
                // Limpiamos UI.

                InMemoryStore.transactions.addAll(remoteList)
                // Pintamos UI con la lista remota ya sincronizada (y persistida en Room).

                snackbarHostState.showSnackbar(
                    message = "Sincronizado con Railway",
                    duration = SnackbarDuration.Short
                )
                // Mensaje de éxito.
            } catch (e: Exception) {
                // Cualquier fallo (HTTP, network, parse, etc.) cae aquí.

                // Fallback local (sin petar)
                val listFromDb = withContext(Dispatchers.IO) { repo.getAllByUser(localUserId) }
                // Volvemos a leer Room.

                InMemoryStore.transactions.clear()
                // Limpiamos UI.

                InMemoryStore.transactions.addAll(listFromDb)
                // Volvemos a pintar datos locales.

                snackbarHostState.showSnackbar(
                    message = "Sync falló: ${e.message ?: e.toString()}",
                    duration = SnackbarDuration.Long
                )
                // Informamos el error.
            }
        }
    }

    // ✅ Al entrar: SOLO Room SIEMPRE (offline-first real)
    LaunchedEffect(Unit) {
        // Se ejecuta una vez cuando entra la pantalla (key = Unit).
        val localUserId = session.getCurrentUserId().orEmpty()
        // ID local actual.

        if (localUserId.isBlank()) {
            // Si no hay sesión: UI lista vacía.
            InMemoryStore.transactions.clear()
        } else {
            // Si hay sesión: cargamos desde Room.
            reloadFromRoom()
        }
    }

    val filteredTransactions = transactions.filter { t ->
        // Aplicación de filtros por fecha (HOY / 7D / 30D / TODO).

        val d = runCatching { LocalDate.parse(t.date, dateFormatter) }.getOrNull()
        // Intentamos parsear la fecha guardada como LocalDate.
        // Si falla, d = null.

        when (selectedFilter.value) {
            "HOY" -> d != null && d == today
            // Solo transacciones de hoy.

            "7D" -> d != null && !d.isBefore(today.minusDays(6)) && !d.isAfter(today)
            // Últimos 7 días incluyendo hoy (hoy - 6 ... hoy).

            "30D" -> d != null && !d.isBefore(today.minusDays(29)) && !d.isAfter(today)
            // Últimos 30 días incluyendo hoy (hoy - 29 ... hoy).

            else -> true
            // "TODO" u otro valor: sin filtro (incluye también las que tengan fecha inválida).
        }
    }

    val sortedTransactions = filteredTransactions.sortedWith(
        compareByDescending<Transaction> { t ->
            // Orden principal: fecha descendente (más reciente primero).
            runCatching { LocalDate.parse(t.date, dateFormatter) }.getOrNull()
            // Si la fecha es inválida, devuelve null y queda “más abajo” según orden natural de nulls.
        }.thenByDescending { it.amount }
        // Segundo criterio: importe descendente.
    )

    val totalGastos = filteredTransactions.filter { it.type == "GASTO" }.sumOf { it.amount }
    // Total de gastos en el rango filtrado.

    val totalIngresos = filteredTransactions.filter { it.type == "INGRESO" }.sumOf { it.amount }
    // Total de ingresos en el rango filtrado.

    val balance = totalIngresos - totalGastos
    // Balance en el rango: ingresos - gastos.

    val gastosPorCategoria = filteredTransactions
        .asSequence()
        // Sequence para procesar eficientemente (lazy).

        .filter { it.type == "GASTO" }
        // Solo gastos.

        .groupBy { it.category }
        // Agrupamos por categoría.

        .mapValues { (_, list) -> list.sumOf { it.amount } }
        // Sumamos importes por categoría.

        .toList()
        // Convertimos a lista de pares (category, sum).

        .sortedByDescending { it.second }
    // Ordenamos categorías por gasto total desc (top categorías primero).

    val totalGastosFiltrados = totalGastos
    // Alias para claridad en cálculos de porcentajes.

    val maxGastoCategoria = gastosPorCategoria.firstOrNull()?.second ?: 0.0
    // Mayor gasto por categoría (para normalizar barra del gráfico).
    // Si no hay categorías, 0.0.

    Scaffold(
        topBar = {
            // Top bar: menú con acciones.
            AppTopBar(
                title = "BudgetWise",
                // Título fijo.

                onRefresh = { syncFromServerThenReload() },
                // Acción refresh: ejecuta sync offline-first best-effort.

                onAddExpense = onAddExpense,
                // Navegar a añadir gasto.

                onAddIncome = onAddIncome,
                // Navegar a añadir ingreso.

                onReports = onReports,
                // Navegar a reportes.

                onSettings = onSettings
                // Navegar a ajustes.
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        // Host de snackbars para mostrar mensajes desde esta pantalla.
    ) { innerPadding ->

        val localUserId = session.getCurrentUserId().orEmpty()
        // Recuperamos localUserId dentro del contenido (por si cambia).

        if (localUserId.isBlank()) {
            // Caso: sesión no disponible (usuario no logueado).
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Sesión no disponible", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Vuelve al login para iniciar sesión.", color = Color.Gray)
            }
            return@Scaffold
            // Cortamos el render normal para no usar repo con userId vacío.
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                // Respetamos padding del Scaffold (top bar).

                .padding(16.dp)
            // Padding general.
        ) {

            // ✅ Confirmación borrado
            if (showDeleteDialog.value && pendingDelete.value != null) {
                // Solo mostramos el AlertDialog si el usuario ha pulsado borrar y hay tx seleccionada.
                val t = pendingDelete.value!!
                // Transacción a borrar (no null en este bloque).

                AlertDialog(
                    onDismissRequest = {
                        // Si se cierra tocando fuera o back:
                        showDeleteDialog.value = false
                        pendingDelete.value = null
                        // Reseteamos estado del diálogo.
                    },
                    title = { Text("Confirmar borrado") },
                    // Título del diálogo.

                    text = {
                        // Cuerpo del diálogo con información de la transacción.
                        Text("¿Quieres borrar este movimiento?\n\n${t.category} · ${formatter.format(t.amount)} · ${t.date}")
                    },

                    confirmButton = {
                        // Botón de confirmación: "Borrar".
                        TextButton(
                            onClick = {
                                // Confirmación de borrado: cerramos diálogo y ejecutamos lógica.
                                showDeleteDialog.value = false
                                pendingDelete.value = null

                                val deleted = t
                                // Guardamos referencia a la transacción eliminada.

                                InMemoryStore.transactions.removeAll { it.id == deleted.id }
                                // 1) UI inmediata: eliminamos de la lista en memoria por id.

                                scope.launch {
                                    // Lanzamos corrutina para snackbar + posibles operaciones IO.
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Movimiento eliminado",
                                        actionLabel = "DESHACER",
                                        duration = SnackbarDuration.Short
                                    )
                                    // Mostramos snackbar con acción DESHACER.
                                    // result indica si el usuario pulsó acción o se cerró por tiempo.

                                    if (result == SnackbarResult.ActionPerformed) {
                                        // DESHACER: UI + Room + Server(best-effort)

                                        InMemoryStore.transactions.add(deleted)
                                        // Volvemos a añadir en UI (en memoria).

                                        withContext(Dispatchers.IO) {
                                            // IO: Room y red.

                                            repo.insertForUser(deleted, localUserId)
                                            // Reinsert en Room para restaurar persistencia.

                                            // ✅ usar remoteUserId REAL (best-effort link)
                                            val rid = runCatching { ensureRemoteLinkedOrNull(localUserId) }.getOrNull()
                                            // Intentamos conseguir remoteUserId sin romper nada.

                                            if (!rid.isNullOrBlank()) {
                                                runCatching { remote.upsertTransaction(rid, deleted.toRemoteIn()) }
                                                // Best-effort: subimos de nuevo la transacción al backend (restauración remota).
                                            }
                                        }
                                    } else {
                                        // Borrado real: Room + Server(best-effort)

                                        withContext(Dispatchers.IO) {
                                            // IO: borrar en Room y, si se puede, en backend.

                                            repo.deleteByIdForUser(deleted.id, localUserId)
                                            // Borrado definitivo en Room SOLO para ese usuario.

                                            // ✅ usar remoteUserId REAL (best-effort link)
                                            val rid = runCatching { ensureRemoteLinkedOrNull(localUserId) }.getOrNull()
                                            // Intentamos remoteUserId (puede ser null si no hay link).

                                            if (!rid.isNullOrBlank()) {
                                                runCatching { remote.deleteTransaction(rid, deleted.id) }
                                                // Best-effort: borrado en backend usando remoteUserId REAL.
                                            }
                                        }
                                    }
                                }
                            }
                        ) { Text("Borrar", color = gastoColor) }
                        // Texto del botón borrar en rojo (gastoColor).
                    },

                    dismissButton = {
                        // Botón cancelar: solo cierra el diálogo.
                        TextButton(
                            onClick = {
                                showDeleteDialog.value = false
                                pendingDelete.value = null
                            }
                        ) { Text("Cancelar") }
                    }
                )
            }

            // ✅ Saldo
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = BudgetBlue),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                // Card azul con el balance principal.
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Saldo Total", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatter.format(balance),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            // Espacio.

            // ✅ Resumen
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                // Card con resumen de ingresos vs gastos.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text("Ingresos", color = ingresoColor, style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(formatter.format(totalIngresos), style = MaterialTheme.typography.titleMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Gastos", color = gastoColor, style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(formatter.format(totalGastos), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            // Espacio.

            // ✅ Botones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onAddExpense,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = gastoColor)
                ) { Text("Añadir gasto") }

                Button(
                    onClick = onAddIncome,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ingresoColor)
                ) { Text("Añadir ingreso") }
            }

            Spacer(modifier = Modifier.height(12.dp))
            // Espacio.

            OutlinedButton(
                onClick = onReports,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Ver reportes") }
            // Botón secundario para reportes.

            Spacer(modifier = Modifier.height(16.dp))
            // Espacio.

            val chipColors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = BudgetBlue.copy(alpha = 0.15f),
                selectedLabelColor = BudgetBlue
            )
            // Colores para chips seleccionados.

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Chips de filtro por rango.

                FilterChip(
                    selected = selectedFilter.value == "HOY",
                    onClick = { selectedFilter.value = "HOY" },
                    label = { Text("Hoy") },
                    colors = chipColors
                )
                FilterChip(
                    selected = selectedFilter.value == "7D",
                    onClick = { selectedFilter.value = "7D" },
                    label = { Text("7 días") },
                    colors = chipColors
                )
                FilterChip(
                    selected = selectedFilter.value == "30D",
                    onClick = { selectedFilter.value = "30D" },
                    label = { Text("30 días") },
                    colors = chipColors
                )
                FilterChip(
                    selected = selectedFilter.value == "TODO",
                    onClick = { selectedFilter.value = "TODO" },
                    label = { Text("Todo") },
                    colors = chipColors
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Espacio.

            // ✅ Categorías
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                // Card con “Gastos por categoría” (top 5) + barra proporcional.
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Gastos por categoría", color = gastoColor, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (gastosPorCategoria.isEmpty()) {
                        // Si no hay gastos en el rango, texto.
                        Text("No hay gastos en este rango.", color = Color.Gray)
                    } else {
                        gastosPorCategoria.take(5).forEach { (cat, amount) ->
                            // Mostramos top 5 categorías por gasto.
                            val pct =
                                if (totalGastosFiltrados > 0.0) (amount / totalGastosFiltrados) * 100.0 else 0.0
                            // Porcentaje del total de gastos filtrados.

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat)
                                    Text("${formatter.format(amount)}  (${String.format("%.0f", pct)}%)")
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                val barFraction = if (maxGastoCategoria > 0.0) {
                                    (amount / maxGastoCategoria).coerceIn(0.0, 1.0).toFloat()
                                } else 0f
                                // barFraction normaliza el gasto de la categoría respecto al máximo (0..1).

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .background(Color(0xFFE0E0E0), shape = MaterialTheme.shapes.small)
                                    // Fondo gris (barra completa).
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(barFraction)
                                            .background(gastoColor, shape = MaterialTheme.shapes.small)
                                        // Barra “rellena” proporcional en rojo.
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                // Espacio entre categorías.
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider()
            Spacer(modifier = Modifier.height(12.dp))
            // Separación visual antes de la lista.

            // ✅ Header lista + acciones
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Movimientos", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Mostrando ${sortedTransactions.size} movimientos", color = Color.Gray)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { syncFromServerThenReload() }) {
                        Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Actualizar")
                        // Botón refresh (sync offline-first).
                    }

                    if (selectedFilter.value != "TODO") {
                        // Si hay filtro activo, mostramos botón para limpiarlo.
                        IconButton(
                            onClick = {
                                selectedFilter.value = "TODO"
                                // Reseteamos filtro a TODO.

                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = "Filtro limpiado",
                                        duration = SnackbarDuration.Short
                                    )
                                    // Feedback al usuario.
                                }
                            }
                        ) {
                            Icon(imageVector = Icons.Filled.Close, contentDescription = "Limpiar filtro")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            // Espacio.

            // ✅ Empty / Lista
            if (sortedTransactions.isEmpty()) {
                // Estado vacío: no hay movimientos para mostrar (en el filtro/rango actual).

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Sin movimientos", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))

                        val emptyMsg =
                            if (transactions.isEmpty())
                                "Aún no has añadido ningún ingreso o gasto."
                            else
                                "No hay movimientos en este rango. Prueba con “Todo”."
                        // Mensaje cambia según:
                        // - lista total vacía: el usuario no ha creado nada aún.
                        // - lista total no vacía pero filtro deja vacío: el rango no tiene resultados.

                        Text(emptyMsg, color = Color.Gray)

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = onAddExpense,
                                colors = ButtonDefaults.buttonColors(containerColor = gastoColor)
                            ) { Text("Añadir gasto") }

                            Button(
                                onClick = onAddIncome,
                                colors = ButtonDefaults.buttonColors(containerColor = ingresoColor)
                            ) { Text("Añadir ingreso") }
                        }
                        // CTA rápida para crear movimientos si está vacío.
                    }
                }
            } else {
                // Lista normal: hay transacciones a mostrar.

                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(sortedTransactions) { t ->
                        // Render de cada transacción (Card).

                        val typeColor = if (t.type == "GASTO") gastoColor else ingresoColor
                        // Color según tipo.

                        val parsedDate = runCatching { LocalDate.parse(t.date, dateFormatter) }.getOrNull()
                        // Parse de fecha para mostrar “Hoy/Ayer”.

                        val displayDate = when (parsedDate) {
                            null -> "Fecha inválida"
                            today -> "Hoy"
                            today.minusDays(1) -> "Ayer"
                            else -> t.date
                        }
                        // Texto de fecha bonito.

                        val signedAmount =
                            (if (t.type == "GASTO") "-" else "+") + formatter.format(t.amount)
                        // Cantidad con signo según tipo.

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = t.category, color = typeColor)
                                    // Categoría de la transacción, coloreada según tipo.

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = signedAmount, color = typeColor)
                                        // Importe con signo.

                                        Spacer(modifier = Modifier.width(6.dp))

                                        IconButton(
                                            onClick = {
                                                pendingDelete.value = t
                                                // Guardamos tx a borrar.

                                                showDeleteDialog.value = true
                                                // Abrimos diálogo de confirmación.
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Borrar",
                                                tint = typeColor
                                                // Icono delete coloreado según tipo.
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = displayDate,
                                        color = if (parsedDate == null) Color.Gray else Color.Unspecified
                                        // Si la fecha es inválida, la mostramos en gris.
                                    )
                                    Text(text = t.type, color = typeColor)
                                    // Muestra "GASTO" o "INGRESO".
                                }

                                if (t.note.isNotBlank()) {
                                    // Solo mostramos notas si hay texto.
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = t.note)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}