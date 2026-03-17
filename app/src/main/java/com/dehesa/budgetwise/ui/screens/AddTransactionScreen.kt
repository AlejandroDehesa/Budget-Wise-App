package com.dehesa.budgetwise.ui.screens
// Paquete de pantallas (screens) de la app.
// AddTransactionScreen parece una pantalla "genérica" / antigua para añadir transacciones,
// distinta a AddExpenseScreen/AddIncomeScreen más “pro”.
// Aquí el flujo es: UI simple + inserción en Room (solo local) y update de InMemoryStore.

import androidx.compose.foundation.layout.*
// Layouts y modificadores de tamaño/espaciado: Column, Row, Spacer, fillMaxSize, etc.

import androidx.compose.material3.Button
// Botón Material3.

import androidx.compose.material3.Text
// Texto Material3.

import androidx.compose.runtime.Composable
// Anotación Compose.

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
// State management básico para inputs (amountText, type, error).

import androidx.compose.ui.Alignment
// Alineación (centrar elementos horizontal/vertical).

import androidx.compose.ui.Modifier
// Modificadores de Compose.

import androidx.compose.ui.graphics.Color
// Color (para mostrar error en rojo).

import androidx.compose.ui.platform.LocalContext
// Para obtener Context dentro de Compose.

import androidx.compose.ui.text.input.KeyboardType
// Tipos de teclado.

import androidx.compose.foundation.text.KeyboardOptions
// Opciones de teclado (ej. numérico).

import androidx.compose.material3.TextField
// Campo de texto Material3 (aquí usas TextField “simple”, no OutlinedTextField).

import androidx.compose.ui.tooling.preview.Preview
// Para poder previsualizar la pantalla en Android Studio.

import androidx.compose.ui.unit.dp
// Unidades dp.

import com.dehesa.budgetwise.data.local.InMemoryStore
// InMemoryStore: lista en memoria para reflejar cambios en UI inmediatamente.

import com.dehesa.budgetwise.data.model.Transaction
// Modelo de dominio Transaction.

import com.dehesa.budgetwise.data.repository.RepositoryProvider
// Proveedor de repositorio de transacciones y SessionManager.

import com.dehesa.budgetwise.ui.theme.BudgetWiseTheme
// Tema Compose de tu app para previews.

import kotlinx.coroutines.CoroutineScope
// Scope manual para lanzar corrutinas (aquí no usas rememberCoroutineScope).

import kotlinx.coroutines.Dispatchers
// Dispatcher IO para operaciones de BD.

import kotlinx.coroutines.launch
// launch para ejecutar la corrutina.

import java.time.LocalDate
// Fecha actual (solo fecha).

import java.time.format.DateTimeFormatter
// Formato de fecha para mostrar/guardar en la transacción.

@Composable
fun AddTransactionScreen(onSaved: () -> Unit) {
    // Pantalla de añadir transacción “simple”.
    // onSaved: callback típico para cerrar la pantalla y volver a la anterior.

    val context = LocalContext.current
    // Context actual (Activity). Se usa para construir repos/session.

    val repo = remember { RepositoryProvider.provideTransactionRepository(context) }
    // Repositorio de transacciones (Room). remember evita recrearlo.

    val session = remember { RepositoryProvider.provideSessionManager(context) }
    // SessionManager (SharedPreferences). remember evita recrearlo.

    val userId = session.getCurrentUserId().orEmpty()
    // localUserId del usuario actual.
    // orEmpty() convierte null en "".
    // Importante: aquí se trabaja solo con localUserId (modo local/offline).

    val amountText = remember { mutableStateOf("") }
    // Estado del campo Importe como string (por lo que escribe el usuario).

    val type = remember { mutableStateOf("GASTO") }
    // Estado del tipo seleccionado (GASTO/INGRESO).
    // Por defecto arranca en "GASTO".

    val error = remember { mutableStateOf("") }
    // Estado para mensajes de error.

    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    // Formato de fecha en dd/MM/yyyy.

    val todayText = LocalDate.now().format(dateFormatter)
    // Fecha de hoy formateada.
    // Se usa como date por defecto en la transacción creada.

    Column(
        modifier = Modifier.fillMaxSize(),
        // Ocupa toda la pantalla.

        verticalArrangement = Arrangement.Center,
        // Centra verticalmente el contenido.

        horizontalAlignment = Alignment.CenterHorizontally
        // Centra horizontalmente el contenido.
    ) {

        Text("Pantalla Añadir")
        // Título simple de la pantalla.

        Spacer(modifier = Modifier.height(16.dp))
        // Espacio.

        Row {
            // Row con 2 botones para seleccionar tipo.

            Button(onClick = { type.value = "GASTO" }) { Text("Gasto") }
            // Botón: setea el tipo a "GASTO".

            Spacer(modifier = Modifier.width(12.dp))
            // Espacio entre botones.

            Button(onClick = { type.value = "INGRESO" }) { Text("Ingreso") }
            // Botón: setea el tipo a "INGRESO".
        }

        Text("Tipo: ${type.value}")
        // Muestra el tipo seleccionado.

        TextField(
            value = amountText.value,
            // Texto actual del campo importe.

            onValueChange = { amountText.value = it },
            // Actualiza estado cuando el usuario escribe.

            label = { Text("Importe") },
            // Label del TextField.

            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            // Teclado numérico.
        )

        if (error.value.isNotEmpty()) {
            // Si hay error, lo mostramos debajo en rojo.

            Text(error.value, color = Color.Red)
        }

        Spacer(modifier = Modifier.height(16.dp))
        // Espacio antes del botón guardar.

        Button(onClick = {
            // Acción principal: validar e insertar transacción.

            val amount = amountText.value.toDoubleOrNull()
            // Intenta convertir el texto a Double.
            // Si no es convertible, devuelve null.

            if (amount == null) {
                // Validación: importe válido.
                error.value = "Importe no válido"
                return@Button
                // Salimos del onClick del botón.
            }

            if (userId.isBlank()) {
                // Validación: debe existir sesión local (localUserId).
                error.value = "Sesión no disponible"
                return@Button
            }

            error.value = ""
            // Limpiamos mensaje de error si todo está OK.

            val newTransaction = Transaction(
                id = java.util.UUID.randomUUID().toString(),
                // ID único de transacción (UUID).

                type = type.value,
                // Tipo seleccionado (GASTO/INGRESO).

                amount = amount,
                // Cantidad validada.

                category = "General",
                // Categoría fija "General" (en esta pantalla simple no hay selector).

                note = "",
                // Nota vacía (no hay input de notas aquí).

                date = todayText
                // Fecha: hoy (formateada).
            )

            InMemoryStore.transactions.add(newTransaction)
            // UI inmediata: añadimos a lista en memoria para que se vea en Home/lista (si se usa InMemoryStore).

            CoroutineScope(Dispatchers.IO).launch {
                // Lanzamos corrutina en IO para insertar en Room (no en hilo principal).
                // Nota: aquí se crea un CoroutineScope manual (no ligado al Composable),
                // pero funcionalmente sirve para hacer el insert en background.

                repo.insertForUser(newTransaction, userId)
                // Insertamos en Room asociado al usuario local.
            }

            onSaved()
            // Cerramos la pantalla (volver atrás/navegar).
        }) {
            Text("Guardar")
            // Texto del botón.
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AddTransactionScreenPreview() {
    // Preview de Android Studio para ver la pantalla sin ejecutar la app.
    BudgetWiseTheme {
        // Aplica el tema de la app al preview.
        AddTransactionScreen(onSaved = {})
        // Llama a la pantalla con un callback vacío para el preview.
    }
}