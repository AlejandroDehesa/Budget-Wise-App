package com.dehesa.budgetwise.ui.components
// Paquete de componentes reutilizables de UI (Jetpack Compose).
// Aquí defines una TopBar personalizada (AppTopBar) con un menú tipo "premium"
// usando un ModalBottomSheet (Material3).

import androidx.compose.foundation.clickable
// clickable() permite que un Composable responda a pulsaciones (tap) como un botón/enlace.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
// Imports de layout (Column/Row/Spacer) y modificadores de tamaño/espaciado.

import androidx.compose.material.icons.Icons
// Contenedor de Material Icons.

import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
// Iconos concretos que se usan en la TopBar / BottomSheet.

import androidx.compose.material3.CenterAlignedTopAppBar
// TopAppBar con título centrado (Material3).

import androidx.compose.material3.ExperimentalMaterial3Api
// Se usa porque ModalBottomSheet / TopAppBar pueden estar marcados como experimental.

import androidx.compose.material3.HorizontalDivider
// Separador horizontal para dividir secciones dentro del BottomSheet.

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
// Icon + IconButton para acciones (tres puntos, cerrar, etc.).

import androidx.compose.material3.ListItem
// Componente Material3 para filas de lista con: icono + texto principal + texto secundario.

import androidx.compose.material3.MaterialTheme
// Acceso a tipografías, colores y estilos del tema Material3.

import androidx.compose.material3.ModalBottomSheet
// Bottom sheet modal (sube desde abajo) estilo Material3.

import androidx.compose.material3.Text
// Composable de texto.

import androidx.compose.material3.TopAppBarDefaults
// Utilidades para configurar colores/estilos de TopAppBar.

import androidx.compose.material3.rememberModalBottomSheetState
// Estado (state) del BottomSheet: abierto/cerrado, animaciones, etc.

import androidx.compose.runtime.Composable
// Anotación para funciones UI de Compose.

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
// Estados y scope de corrutinas para controlar el BottomSheet con animaciones.

import androidx.compose.ui.graphics.Color
// Clase Color (para definir tint, texto, etc.).

import androidx.compose.ui.unit.dp
// Unidades dp para padding/altura.

import com.dehesa.budgetwise.ui.theme.BudgetBlue
// Color personalizado del tema del proyecto (azul corporativo).

import kotlinx.coroutines.launch
// launch() para lanzar corrutinas desde el scope (animación hide del sheet).

@OptIn(ExperimentalMaterial3Api::class)
// Opt-in para APIs experimentales de Material3 usadas en este archivo.
@Composable
fun AppTopBar(
    title: String,
    // Título que se muestra en el centro de la TopBar (Home, Ajustes, etc.).

    onRefresh: (() -> Unit)? = null,
    // Callback opcional: recargar movimientos/sincronización local.
    // Si es null, no se muestra esa opción en el menú.

    onAddExpense: (() -> Unit)? = null,
    // Callback opcional: navegar a añadir gasto.

    onAddIncome: (() -> Unit)? = null,
    // Callback opcional: navegar a añadir ingreso.

    onReports: (() -> Unit)? = null,
    // Callback opcional: navegar a reportes.

    onSettings: (() -> Unit)? = null
    // Callback opcional: navegar a ajustes.
) {
    val scope = rememberCoroutineScope()
    // Scope de corrutinas asociado al ciclo de vida de este Composable.
    // Se usa para ejecutar animaciones/cierres del sheet sin bloquear UI.

    val showSheet = remember { mutableStateOf(false) }
    // Estado booleano: controla si el ModalBottomSheet está visible o no.
    // - false: no se muestra
    // - true: se muestra

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Estado del BottomSheet:
    // skipPartiallyExpanded=true hace que no se quede a medio expandir; va directo a expandido/oculto.

    fun closeSheet() {
        // Función local para cerrar el sheet con animación y actualizar el estado.

        scope.launch {
            // Lanzamos una corrutina para poder llamar a sheetState.hide() (suspend).
            sheetState.hide()
            // Oculta el sheet (animación).
            showSheet.value = false
            // Actualizamos el flag para que Compose deje de renderizar el ModalBottomSheet.
        }
    }

    // ✅ BottomSheet premium
    if (showSheet.value) {
        // Si showSheet es true, renderizamos el ModalBottomSheet.

        ModalBottomSheet(
            onDismissRequest = { showSheet.value = false },
            // Se ejecuta cuando el usuario toca fuera del sheet o hace gesto de cerrar.
            // Aquí simplemente ocultamos el sheet (sin animación explícita).

            sheetState = sheetState,
            // Pasamos el estado del sheet para controlarlo (hide, etc.).

            containerColor = MaterialTheme.colorScheme.surface
            // Color de fondo del sheet (según tema).
        ) {
            Column(
                modifier = androidx.compose.ui.Modifier
                    // Modifier: cambios de layout/estilo a este Column.

                    .fillMaxWidth()
                    // Ocupa el ancho completo.

                    .padding(horizontal = 16.dp, vertical = 10.dp)
                // Padding interior del contenido del sheet.
            ) {
                // Header de sheet: título + X
                Row(
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                    // Row ocupa todo el ancho.

                    horizontalArrangement = Arrangement.SpaceBetween
                    // Coloca el título a la izquierda y el botón "X" a la derecha.
                ) {
                    Text("Menú", style = MaterialTheme.typography.titleMedium)
                    // Título del sheet: "Menú".

                    IconButton(onClick = { closeSheet() }) {
                        // Botón de cerrar (X) en la esquina derecha.

                        Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                        // Icono de cerrar con descripción accesible.
                    }
                }

                Spacer(modifier = androidx.compose.ui.Modifier.height(6.dp))
                // Separación vertical pequeña.

                HorizontalDivider()
                // Línea horizontal para separar header del resto.

                Spacer(modifier = androidx.compose.ui.Modifier.height(10.dp))
                // Separación vertical.

                // Sección Acciones
                Text("Acciones", style = MaterialTheme.typography.labelLarge, color = Color.Gray)
                // Encabezado de sección "Acciones" en gris.

                Spacer(modifier = androidx.compose.ui.Modifier.height(6.dp))
                // Espacio antes de los items.

                if (onRefresh != null) {
                    // Solo mostramos este item si el callback existe.

                    ListItem(
                        headlineContent = { Text("Recargar movimientos") },
                        // Texto principal.

                        leadingContent = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                        // Icono a la izquierda (refresh).

                        supportingContent = { Text("Vuelve a leer los datos desde Room") },
                        // Texto secundario (subtítulo).

                        modifier = androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            // Ocupa todo el ancho para que sea fácil pulsar.

                            .clickable { closeSheet(); onRefresh?.invoke() }
                            // clickable: al pulsar:
                            // 1) cerramos el sheet
                            // 2) ejecutamos el callback de recarga
                            // (el ?.invoke() es redundante porque ya comprobamos != null, pero es seguro)

                            .padding(vertical = 2.dp),
                        // Un poco de padding vertical extra.

                        trailingContent = {}
                        // Sin contenido a la derecha.
                    )
                    // Comentario original:
                    // ListItem en Material3 ya es "click-friendly", pero aquí se usa clickable para control total.
                }

                if (onAddExpense != null) {
                    // Solo mostramos este item si el callback existe.

                    ListItem(
                        headlineContent = { Text("Añadir gasto") },
                        // Texto principal.

                        leadingContent = { Icon(Icons.Filled.Add, contentDescription = null) },
                        // Icono (Add).

                        supportingContent = { Text("Registra un gasto rápido") },
                        // Texto secundario.

                        modifier = androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            // Ocupa todo el ancho.

                            .clickable { closeSheet(); onAddExpense?.invoke() }
                            // Al pulsar: cerrar sheet + navegar/acción.

                            .padding(vertical = 2.dp),
                        // Padding vertical extra.

                        trailingContent = {}
                        // Sin contenido a la derecha.
                    )
                }

                if (onAddIncome != null) {
                    // Solo mostramos este item si el callback existe.

                    ListItem(
                        headlineContent = { Text("Añadir ingreso") },
                        // Texto principal.

                        leadingContent = { Icon(Icons.Filled.Add, contentDescription = null) },
                        // Icono (Add).

                        supportingContent = { Text("Registra un ingreso") },
                        // Texto secundario.

                        modifier = androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            // Ocupa todo el ancho.

                            .clickable { closeSheet(); onAddIncome?.invoke() }
                            // Al pulsar: cerrar sheet + navegar/acción.

                            .padding(vertical = 2.dp),
                        // Padding vertical.

                        trailingContent = {}
                        // Sin contenido a la derecha.
                    )
                }

                Spacer(modifier = androidx.compose.ui.Modifier.height(10.dp))
                // Espacio antes de la siguiente sección.

                HorizontalDivider()
                // Separador entre secciones.

                Spacer(modifier = androidx.compose.ui.Modifier.height(10.dp))
                // Espacio.

                // Sección Navegación
                Text("Navegación", style = MaterialTheme.typography.labelLarge, color = Color.Gray)
                // Encabezado "Navegación".

                Spacer(modifier = androidx.compose.ui.Modifier.height(6.dp))
                // Espacio.

                if (onReports != null) {
                    // Item a Reportes si callback existe.

                    ListItem(
                        headlineContent = { Text("Reportes") },
                        // Texto principal.

                        leadingContent = { Icon(Icons.Filled.List, contentDescription = null) },
                        // Icono lista.

                        supportingContent = { Text("Analiza tu actividad") },
                        // Texto secundario.

                        modifier = androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            // Ancho completo.

                            .clickable { closeSheet(); onReports?.invoke() }
                            // Cerrar + navegar a reportes.

                            .padding(vertical = 2.dp),
                        // Padding vertical.

                        trailingContent = {}
                        // Sin trailing.
                    )
                }

                if (onSettings != null) {
                    // Item a Ajustes si callback existe.

                    ListItem(
                        headlineContent = { Text("Ajustes") },
                        // Texto principal.

                        leadingContent = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        // Icono settings.

                        supportingContent = { Text("Cuenta, datos demo, cerrar sesión") },
                        // Subtítulo.

                        modifier = androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            // Ancho completo.

                            .clickable { closeSheet(); onSettings?.invoke() }
                            // Cerrar + navegar a settings.

                            .padding(vertical = 2.dp),
                        // Padding.

                        trailingContent = {}
                        // Sin trailing.
                    )
                }

                Spacer(modifier = androidx.compose.ui.Modifier.height(16.dp))
                // Espacio inferior final del sheet para que respire.
            }
        }
    }

    // ✅ TopBar con 3 puntos a la izquierda + título centrado
    CenterAlignedTopAppBar(
        title = {
            // Slot "title" de la TopAppBar.

            Text(
                text = title,
                // Muestra el título recibido por parámetro.

                color = Color.White,
                // Texto blanco para contraste con el fondo azul.

                style = MaterialTheme.typography.titleLarge
                // Tipografía grande (según tema).
            )
        },

        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = BudgetBlue
            // Fondo de la TopBar (color corporativo de tu app).
        ),

        navigationIcon = {
            // Slot del icono de navegación (a la izquierda).
            // Aquí lo usas como "Menú" (tres puntos) en vez de back arrow.

            IconButton(onClick = { showSheet.value = true }) {
                // Al pulsar, se muestra el BottomSheet (Menú).

                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    // Icono de tres puntos verticales.

                    contentDescription = "Menú",
                    // Descripción para accesibilidad.

                    tint = Color.White
                    // Icono blanco para contraste.
                )
            }
        },

        actions = {}
        // Slot de acciones a la derecha. Está vacío porque todas las acciones van al menú (BottomSheet).
    )
}