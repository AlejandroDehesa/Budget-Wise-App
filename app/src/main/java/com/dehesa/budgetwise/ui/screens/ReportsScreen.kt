package com.dehesa.budgetwise.ui.screens
// Paquete de pantallas (screens).
// ReportsScreen es la pantalla de análisis/resumen:
// - Trabaja directamente sobre InMemoryStore.transactions (lo que esté cargado en memoria).
// - Aplica filtros por rango temporal (HOY, 7D, 30D, TODO).
// - Calcula totales (ingresos, gastos, balance).
// - Calcula “top categorías de gasto” con barras proporcionales.
// - Muestra una lista corta de los últimos movimientos (top 10).
// Importante: NO lee Room directamente aquí; depende de que HomeScreen ya haya cargado Room en InMemoryStore.

import androidx.compose.foundation.background
// background() para dibujar barras (fondo gris + relleno rojo).

import androidx.compose.foundation.layout.*
// Layouts: Column, Row, Box, Spacer, fillMaxWidth, padding, etc.

import androidx.compose.foundation.lazy.LazyColumn
// Lista perezosa para mostrar los últimos movimientos.

import androidx.compose.foundation.lazy.items
// Helper para iterar items en LazyColumn.

import androidx.compose.material3.*
// Material3: Scaffold, Card, Text, FilterChip, etc.

import androidx.compose.runtime.Composable
// Anotación Compose.

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
// State para selectedFilter.

import androidx.compose.ui.Alignment
// Alineación.

import androidx.compose.ui.Modifier
// Modifiers.

import androidx.compose.ui.graphics.Color
// Colores.

import androidx.compose.ui.unit.dp
// dp.

import com.dehesa.budgetwise.data.local.InMemoryStore
// Fuente de datos en memoria para la pantalla.

import com.dehesa.budgetwise.ui.components.AppTopBarBack
// TopBar con botón de volver.

import java.text.NumberFormat
// Formateo de moneda.

import java.time.LocalDate
// Fechas para filtros.

import java.time.format.DateTimeFormatter
// Formato dd/MM/yyyy para parsear Transaction.date.

import java.util.Locale
// Locale "es_ES" para moneda.

@Composable
fun ReportsScreen(onBack: () -> Unit) {
    // Pantalla de reportes.
    // onBack: callback para volver a la pantalla anterior.

    val transactions = InMemoryStore.transactions
    // Lista de transacciones en memoria.
    // Se asume que está actualizada (por ejemplo, cargada desde Room en HomeScreen).

    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "ES"))
    // Formateador de moneda en español.

    val gastoColor = Color(0xFFC62828)
    // Color rojo para gastos.

    val ingresoColor = Color(0xFF2E7D32)
    // Color verde para ingresos.

    val selectedFilter = remember { mutableStateOf("30D") } // por defecto útil
    // Estado del filtro seleccionado.
    // Por defecto "30D" (últimos 30 días), porque normalmente es el rango más útil.

    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    // Formato esperado para parsear Transaction.date.

    val today = LocalDate.now()
    // Fecha actual para comparaciones.

    val filtered = transactions.filter { t ->
        // Filtramos por fecha según el chip seleccionado.

        val d = runCatching { LocalDate.parse(t.date, dateFormatter) }.getOrNull()
        // Intentamos parsear la fecha; si falla, d = null.

        when (selectedFilter.value) {
            "HOY" -> d != null && d == today
            // Solo hoy.

            "7D" -> d != null && !d.isBefore(today.minusDays(6)) && !d.isAfter(today)
            // Últimos 7 días incluyendo hoy.

            "30D" -> d != null && !d.isBefore(today.minusDays(29)) && !d.isAfter(today)
            // Últimos 30 días incluyendo hoy.

            else -> true
            // "TODO" u otro: no filtra (incluye incluso fechas inválidas).
        }
    }

    val sorted = filtered.sortedByDescending { t ->
        // Ordenamos por fecha descendente (más reciente primero).
        runCatching { LocalDate.parse(t.date, dateFormatter) }.getOrNull()
        // Si la fecha es inválida, el resultado será null y quedará al final según orden natural.
    }

    val totalGastos = filtered.filter { it.type == "GASTO" }.sumOf { it.amount }
    // Suma total de gastos (solo del rango filtrado).

    val totalIngresos = filtered.filter { it.type == "INGRESO" }.sumOf { it.amount }
    // Suma total de ingresos (solo del rango filtrado).

    val balance = totalIngresos - totalGastos
    // Balance: ingresos - gastos en el rango.

    val gastosPorCategoria = filtered
        .asSequence()
        // Usamos Sequence para hacer pipeline lazy.

        .filter { it.type == "GASTO" }
        // Solo gastos.

        .groupBy { it.category }
        // Agrupar por categoría.

        .mapValues { (_, list) -> list.sumOf { it.amount } }
        // Sumar importes por categoría.

        .toList()
        // Convertimos a lista de pares (cat, sum).

        .sortedByDescending { it.second }
    // Ordenamos por importe descendente.

    val maxCat = gastosPorCategoria.firstOrNull()?.second ?: 0.0
    // Máximo gasto entre categorías (para normalizar el tamaño de barra).
    // Si no hay categorías, 0.0.

    Scaffold(
        topBar = { AppTopBarBack("Reportes") { onBack() } }
        // TopBar con back y título "Reportes".
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                // Respeta el padding del scaffold.

                .padding(16.dp)
            // Padding general.
        ) {

            // Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Chips para cambiar el filtro.

                FilterChip(
                    selected = selectedFilter.value == "HOY",
                    onClick = { selectedFilter.value = "HOY" },
                    label = { Text("Hoy") }
                )
                FilterChip(
                    selected = selectedFilter.value == "7D",
                    onClick = { selectedFilter.value = "7D" },
                    label = { Text("7 días") }
                )
                FilterChip(
                    selected = selectedFilter.value == "30D",
                    onClick = { selectedFilter.value = "30D" },
                    label = { Text("30 días") }
                )
                FilterChip(
                    selected = selectedFilter.value == "TODO",
                    onClick = { selectedFilter.value = "TODO" },
                    label = { Text("Todo") }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            // Espacio.

            // Totales (3 cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dos cards en fila: ingresos y gastos.

                Card(modifier = Modifier.weight(1f)) {
                    // Card ingresos.
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Ingresos", color = ingresoColor)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(formatter.format(totalIngresos))
                    }
                }

                Card(modifier = Modifier.weight(1f)) {
                    // Card gastos.
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Gastos", color = gastoColor)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(formatter.format(totalGastos))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            // Espacio.

            Card(modifier = Modifier.fillMaxWidth()) {
                // Card balance (ocupa todo el ancho).
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Balance", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatter.format(balance),
                        color = if (balance >= 0) ingresoColor else gastoColor,
                        // Verde si balance >= 0, rojo si negativo.

                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            // Espacio.

            // Categorías (barras)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Top categorías de gasto", color = gastoColor)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (gastosPorCategoria.isEmpty()) {
                        // Si no hay gastos, mensaje.
                        Text("No hay gastos en este rango.")
                    } else {
                        gastosPorCategoria.take(6).forEach { (cat, amount) ->
                            // Mostramos top 6 categorías.

                            val fraction = if (maxCat > 0.0) (amount / maxCat).toFloat() else 0f
                            // Fracción para la barra (0..1) normalizada por el máximo.

                            val pct = if (totalGastos > 0.0) (amount / totalGastos) * 100.0 else 0.0
                            // Porcentaje sobre el total de gastos filtrados.

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat)
                                    Text("${formatter.format(amount)} (${String.format("%.0f", pct)}%)")
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .background(Color(0xFFE0E0E0), shape = MaterialTheme.shapes.small)
                                    // Fondo gris de la barra.
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                            .background(gastoColor, shape = MaterialTheme.shapes.small)
                                        // Barra rellena roja, limitada 0..1 por seguridad.
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                // Espacio entre categorías.
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            // Espacio.

            Text("Últimos movimientos")
            // Cabecera de lista.

            Spacer(modifier = Modifier.height(8.dp))

            if (sorted.isEmpty()) {
                // Si no hay resultados en el rango, mostramos mensaje.
                Text("No hay movimientos en este rango.")
            } else {
                // Si hay resultados, mostramos top 10.
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(sorted.take(10)) { t ->
                        // Render de cada transacción.

                        val typeColor = if (t.type == "GASTO") gastoColor else ingresoColor
                        // Color según tipo.

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(t.category, color = typeColor)
                                    // Categoría.

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(t.date, color = Color.Gray)
                                    // Fecha (tal cual string).
                                }

                                Text(
                                    text = (if (t.type == "GASTO") "-" else "+") + formatter.format(t.amount),
                                    // Importe con signo.

                                    color = typeColor
                                    // Coloreado según tipo.
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}