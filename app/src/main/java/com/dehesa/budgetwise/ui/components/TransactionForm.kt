package com.dehesa.budgetwise.ui.components
// Paquete de componentes reutilizables de UI.
// TransactionForm es un formulario genérico para crear una transacción (ingreso/gasto)
// con: cantidad, categoría, fecha, notas y botón de guardar.
// Se reutiliza en pantallas como AddIncomeScreen / AddExpenseScreen.

import androidx.compose.foundation.layout.*
// Imports de layout: Column, Spacer, fillMaxWidth, padding, height, etc.

import androidx.compose.foundation.text.KeyboardOptions
// Configuración del teclado para campos de texto (ej: numérico).

import androidx.compose.material.icons.Icons
// Contenedor de iconos Material.

import androidx.compose.material.icons.filled.DateRange
// Icono de calendario.

import androidx.compose.material3.*
// Imports de Material3: Text, Button, OutlinedTextField, DatePickerDialog, etc.

import androidx.compose.runtime.Composable
// Anotación Compose.

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
// State management básico (remember + mutableStateOf) para controlar inputs del formulario.

import androidx.compose.ui.Modifier
// Modifier para layout/estilo.

import androidx.compose.ui.text.input.KeyboardType
// Tipos de teclado (Number, Text, Email, etc.).

import androidx.compose.ui.unit.dp
// Unidades dp.

import java.time.Instant
// Para convertir millis de DatePicker a fecha.

import java.time.LocalDate
// Tipo de fecha (sin hora) usado para mostrar la fecha elegida.

import java.time.ZoneId
// Zona horaria del sistema para convertir Instant a LocalDate.

import java.time.format.DateTimeFormatter
// Formateo de fechas a string tipo "dd/MM/yyyy".

@OptIn(ExperimentalMaterial3Api::class)
// DatePicker/ExposedDropdownMenuBox pueden requerir opt-in experimental en Material3.
@Composable
fun TransactionForm(
    title: String,
    // Título del formulario (ej: "Añadir gasto" o "Añadir ingreso").

    buttonText: String,
    // Texto del botón final (ej: "Guardar gasto", "Guardar ingreso").

    buttonColor: androidx.compose.ui.graphics.Color,
    // Color del botón (se pasa desde fuera para diferenciar gasto/ingreso).

    onSave: (Double, String, String, String) -> Unit
    // Callback que se ejecuta si la validación es correcta.
    // Firma: (amount, category, note, date) -> Unit
) {
    //Variable para el importe del teclado numerico
    val amountText = remember { mutableStateOf("") }
    // Estado del campo "Cantidad" como texto (porque el usuario teclea strings).
    // Luego se convierte a Double con validación.

    //Categorías predeterminadas (como la maqueta)
    val categories = listOf("Salario", "Alimentación", "Transporte", "Hogar", "Ocio", "General")
    // Lista fija de categorías disponibles para el desplegable.
    // "General" se usa como valor por defecto.

    //Variable para categoria (desplegable)
    val categoryText = remember { mutableStateOf("General") }
    // Estado del valor seleccionado en el dropdown (texto de la categoría).

    val categoryExpanded = remember { mutableStateOf(false) }
    // Estado que controla si el menú desplegable está abierto (true) o cerrado (false).

    //Fecha: por defecto HOY
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    // Formato de fecha que se mostrará en el campo (día/mes/año).

    val dateText = remember { mutableStateOf(LocalDate.now().format(dateFormatter)) }
    // Estado del texto de fecha.
    // Por defecto: hoy (LocalDate.now()) formateado.

    //Dialog calendario
    val showDatePicker = remember { mutableStateOf(false) }
    // Controla si se muestra el DatePickerDialog.

    val datePickerState = rememberDatePickerState()
    // Estado interno del DatePicker (fecha seleccionada, etc.).
    // selectedDateMillis se lee al confirmar.

    //Variable para notas
    val noteText = remember { mutableStateOf("") }
    // Estado del campo "Notas" (texto libre).

    //Variable para posible error al convertir a double
    val error = remember { mutableStateOf("") }
    // Estado para mostrar mensajes de error (ej: "Cantidad no válida").

    //Calendario
    if (showDatePicker.value) {
        // Si showDatePicker es true, renderizamos el diálogo de calendario.

        DatePickerDialog(
            onDismissRequest = { showDatePicker.value = false },
            // Cuando el usuario toca fuera o cancela el diálogo, lo cerramos.

            confirmButton = {
                // Botón "OK" del diálogo.

                TextButton(onClick = {
                    // Al confirmar, leemos selectedDateMillis.

                    val millis = datePickerState.selectedDateMillis
                    // selectedDateMillis contiene la fecha elegida en milisegundos desde epoch (UTC).

                    if (millis != null) {
                        // Si hay una fecha seleccionada, convertimos a LocalDate.

                        val picked = Instant.ofEpochMilli(millis)
                            // Convertimos millis -> Instant.

                            .atZone(ZoneId.systemDefault())
                            // Convertimos Instant -> ZonedDateTime con la zona del sistema.

                            .toLocalDate()
                        // Nos quedamos solo con la fecha (sin hora).

                        dateText.value = picked.format(dateFormatter)
                        // Actualizamos el estado del texto de fecha en el formato dd/MM/yyyy.
                    }

                    showDatePicker.value = false
                    // Cerramos el diálogo tras confirmar.
                }) { Text("OK") }
                // Texto visible del botón de confirmación.
            },

            dismissButton = {
                // Botón de cancelar.

                TextButton(onClick = { showDatePicker.value = false }) { Text("Cancelar") }
                // Cierra el diálogo sin cambiar la fecha.
            }
        ) {
            DatePicker(state = datePickerState)
            // Contenido del diálogo: el selector de fechas.
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // El formulario ocupa todo el ancho disponible.

            .padding(16.dp)
        // Padding general del formulario.
    ) {
        Text(title)
        // Muestra el título del formulario.

        Spacer(modifier = Modifier.height(12.dp))
        // Espacio vertical.

        Text("Cantidad:")
        // Etiqueta del campo de cantidad.

        Spacer(modifier = Modifier.height(6.dp))
        // Espacio pequeño.

        OutlinedTextField(
            value = amountText.value,
            // Valor actual del campo.

            onValueChange = { amountText.value = it },
            // Cada vez que el usuario escribe, actualizamos el estado.

            placeholder = { Text("€ 0.00") },
            // Placeholder cuando está vacío.

            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            // Teclado numérico.

            modifier = Modifier.fillMaxWidth()
            // Campo ocupa el ancho completo.
        )

        Spacer(modifier = Modifier.height(12.dp))
        // Espacio.

        Text("Categoría:")
        // Etiqueta de categoría.

        Spacer(modifier = Modifier.height(6.dp))
        // Espacio.

        ExposedDropdownMenuBox(
            expanded = categoryExpanded.value,
            // Si es true, el menú está abierto.

            onExpandedChange = { categoryExpanded.value = !categoryExpanded.value },
            // Al pulsar el campo, alterna abrir/cerrar.

            modifier = Modifier.fillMaxWidth()
            // Ocupa todo el ancho.
        ) {
            OutlinedTextField(
                value = categoryText.value,
                // Muestra la categoría seleccionada.

                onValueChange = { },
                // No se permite escribir manualmente (es readOnly).

                readOnly = true,
                // Campo solo lectura: se selecciona desde el menú.

                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded.value)
                    // Icono típico del dropdown (flecha arriba/abajo) sincronizado con expanded.
                },

                modifier = Modifier
                    .menuAnchor()
                    // Marca este TextField como "ancla" del menú desplegable.

                    .fillMaxWidth()
                // Ocupa el ancho completo.
            )

            ExposedDropdownMenu(
                expanded = categoryExpanded.value,
                // Controla si se renderiza el menú.

                onDismissRequest = { categoryExpanded.value = false }
                // Cierra el menú al tocar fuera.
            ) {
                categories.forEach { c ->
                    // Creamos un item por cada categoría.

                    DropdownMenuItem(
                        text = { Text(c) },
                        // Texto del item.

                        onClick = {
                            // Cuando se selecciona una categoría:
                            categoryText.value = c
                            // Guardamos la categoría seleccionada.

                            categoryExpanded.value = false
                            // Cerramos el menú.
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        // Espacio.

        Text("Fecha:")
        // Etiqueta de fecha.

        Spacer(modifier = Modifier.height(6.dp))
        // Espacio.

        OutlinedTextField(
            value = dateText.value,
            // Muestra la fecha seleccionada como texto.

            onValueChange = { },
            // No editable manualmente.

            readOnly = true,
            // Solo lectura: se cambia con DatePicker.

            trailingIcon = {
                // Icono al final del TextField para abrir el calendario.

                IconButton(onClick = { showDatePicker.value = true }) {
                    // Al pulsar, mostramos el DatePickerDialog.

                    Icon(Icons.Filled.DateRange, contentDescription = "Abrir calendario")
                    // Icono de calendario.
                }
            },

            modifier = Modifier.fillMaxWidth()
            // Ocupa todo el ancho.
        )

        Spacer(modifier = Modifier.height(12.dp))
        // Espacio.

        Text("Notas:")
        // Etiqueta de notas.

        Spacer(modifier = Modifier.height(6.dp))
        // Espacio.

        OutlinedTextField(
            value = noteText.value,
            // Valor actual de notas.

            onValueChange = { noteText.value = it },
            // Actualiza estado cuando el usuario escribe.

            modifier = Modifier.fillMaxWidth()
            // Ocupa todo el ancho.
        )

        if (error.value.isNotEmpty()) {
            // Si hay un error, lo mostramos debajo.

            Spacer(modifier = Modifier.height(10.dp))
            // Espacio.

            Text(error.value)
            // Muestra mensaje de error (sin estilo rojo explícito aquí).
        }

        Spacer(modifier = Modifier.height(16.dp))
        // Espacio antes del botón.

        Button(
            onClick = {
                // Acción principal: validar y ejecutar onSave si todo está OK.

                val cleaned = amountText.value.replace(',', '.').trim()
                // Normalizamos la cantidad:
                // - reemplazamos coma por punto para permitir formato español "10,50".
                // - trim() para limpiar espacios.

                val amount = cleaned.toDoubleOrNull()
                // Intentamos convertir a Double. Si falla, devuelve null.

                if (amount == null) {
                    // Si no es convertible, error.
                    error.value = "Cantidad no válida"
                } else {
                    // Si es válido:
                    error.value = ""
                    // Limpiamos error.

                    onSave(
                        amount,
                        // Cantidad convertida a Double.

                        categoryText.value.trim(),
                        // Categoría seleccionada (limpia espacios).

                        noteText.value.trim(),
                        // Notas (limpia espacios).

                        dateText.value.trim()
                        // Fecha en formato dd/MM/yyyy (limpia espacios).
                    )
                    // Importante: este callback no guarda directamente aquí;
                    // delega al caller (pantalla) para decidir qué hacer:
                    // - añadir a InMemoryStore
                    // - insertar en Room
                    // - sync remoto best-effort
                }
            },

            colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
            // Color del botón definido desde fuera (ej: rojo/verde según gasto/ingreso).

            modifier = Modifier
                .fillMaxWidth()
                // Botón ocupa todo el ancho.

                .height(48.dp)
            // Altura fija del botón.
        ) {
            Text(buttonText)
            // Texto del botón (ej: "Guardar").
        }
    }
}