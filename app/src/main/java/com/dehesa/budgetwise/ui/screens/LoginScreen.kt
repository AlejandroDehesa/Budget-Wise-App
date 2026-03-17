package com.dehesa.budgetwise.ui.screens
// Paquete de pantallas (screens).
// LoginScreen implementa el login "cloud-first + fallback local":
// - Intenta primero login remoto (Railway) y hace upsert en Room (multi-dispositivo).
// - Si falla el remoto, intenta login local (offline).
// - Si hay sesión guardada (SessionManager.isLoggedIn), hace auto-login y entra directo.
// Además, tiene una UI "premium" con gradientes, card redondeada y campos tipo "pill".

import androidx.compose.foundation.background
// background() para pintar el fondo (gradiente).

import androidx.compose.foundation.layout.*
// Layouts: Box, Column, Row, Spacer, fillMaxSize, padding, etc.

import androidx.compose.foundation.shape.RoundedCornerShape
// Forma redondeada para Cards, botones y TextFields tipo "píldora".

import androidx.compose.material.icons.Icons
// Contenedor de iconos Material.

import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
// Iconos: email y candado para los campos.

import androidx.compose.material3.*
// Componentes Material3: Scaffold, Card, OutlinedTextField, Button, etc.

import androidx.compose.runtime.*
// State Compose: remember, mutableStateOf, LaunchedEffect, etc.

import androidx.compose.ui.Alignment
// Alineaciones.

import androidx.compose.ui.Modifier
// Modifiers.

import androidx.compose.ui.draw.clip
// clip() para recortar corners redondeados en los campos.

import androidx.compose.ui.draw.shadow
// shadow() para sombreado "premium" del Card.

import androidx.compose.ui.graphics.Brush
// Brush para gradientes (linearGradient/verticalGradient).

import androidx.compose.ui.graphics.Color
// Color.

import androidx.compose.ui.platform.LocalContext
// Context actual (para repositorios y session manager).

import androidx.compose.ui.text.TextStyle
// TextStyle para estilos personalizados.

import androidx.compose.ui.text.font.FontWeight
// Peso de fuente (SemiBold, Medium, etc.).

import androidx.compose.ui.text.input.PasswordVisualTransformation
// VisualTransformation para ocultar password (••••).

import androidx.compose.ui.text.input.VisualTransformation
// VisualTransformation general (None para mostrar).

import androidx.compose.ui.unit.dp
// dp.

import androidx.compose.ui.unit.sp
// sp para tamaños de texto.

import com.dehesa.budgetwise.data.repository.RepositoryProvider
// Proveedor de repositorios y SessionManager.

import com.dehesa.budgetwise.ui.theme.BudgetBlue
// Color corporativo (azul).

import kotlinx.coroutines.launch
// launch para corrutinas (login asíncrono).

@Composable
fun LoginScreen(
    onLogin: () -> Unit,
    // Callback cuando login finaliza con éxito (navegar a HOME).

    onGoToSignUp: () -> Unit,
    // Callback para navegar a pantalla de registro.

    onForgotPassword: (() -> Unit)? = null
    // Callback opcional para "Olvidé mi contraseña".
    // Si es null, se deshabilita/oculta (aquí se deshabilita).
) {
    val context = LocalContext.current
    // Context para construir dependencias.

    val session = remember { RepositoryProvider.provideSessionManager(context) }
    // SessionManager: guarda localUserId y remoteUserId en prefs.

    val userRepo = remember { RepositoryProvider.provideUserRepository(context) }
    // UserRepository: contiene loginLocal y loginRemoteAndUpsertLocal.

    val scope = rememberCoroutineScope()
    // Scope de corrutinas del Composable.

    LaunchedEffect(Unit) {
        // Auto-login:
        // Si ya hay sesión guardada (localUserId), entramos directamente sin pedir credenciales otra vez.
        if (session.isLoggedIn()) onLogin()
    }

    var email by remember { mutableStateOf("") }
    // Estado del email introducido.

    var pass by remember { mutableStateOf("") }
    // Estado de la contraseña introducida.

    var error by remember { mutableStateOf<String?>(null) }
    // Estado de error: null = no hay error; String = mensaje a mostrar.

    var loading by remember { mutableStateOf(false) }
    // Estado para bloquear inputs y mostrar spinner mientras se procesa login.

    var showPass by remember { mutableStateOf(false) }
    // Estado para mostrar/ocultar password.

    val bgBrush = Brush.linearGradient(
        colors = listOf(
            BudgetBlue.copy(alpha = 0.95f),
            // Inicio del gradiente (azul BudgetWise casi opaco).

            Color(0xFF2B5DDE),
            // Azul medio.

            Color(0xFF7CB7FF)
            // Azul claro.
        )
    )
    // Gradiente principal de fondo de la pantalla.

    @Composable
    fun pillColors() = TextFieldDefaults.colors(
        // Función local que devuelve un set de colores para los TextFields estilo “píldora”.
        // Está dentro del Composable para poder usar MaterialTheme y recomponer si cambia tema.

        focusedContainerColor = Color(0xFFF2F5FA),
        unfocusedContainerColor = Color(0xFFF2F5FA),
        disabledContainerColor = Color(0xFFF2F5FA),
        // Fondo claro uniforme en todos los estados.

        // ✅ NUEVO: lo que tú escribes en negro fuerte
        focusedTextColor = Color(0xFF0F1A2A),
        unfocusedTextColor = Color(0xFF0F1A2A),
        disabledTextColor = Color(0xFF0F1A2A),
        // Color del texto introducido por el usuario (antes se veía gris flojo).
        // Esto asegura legibilidad.

        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        // Quitamos la línea/borde inferior por defecto (estilo "pill" limpio).

        cursorColor = BudgetBlue
        // Color del cursor.
    )

    Scaffold(containerColor = Color.Transparent) { innerPadding ->
        // Scaffold con fondo transparente porque el fondo real es el gradiente del Box.

        Box(
            modifier = Modifier
                .fillMaxSize()
                // Ocupa toda la pantalla.

                .background(bgBrush)
                // Fondo gradiente.

                .padding(innerPadding)
            // Respeta padding interno del Scaffold.
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // Coloca este Box en la parte inferior.

                    .fillMaxWidth()
                    // Ancho completo.

                    .height(260.dp)
                    // Altura fija del “velo” blanco inferior.

                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.00f),
                                // Arriba: transparente.

                                Color.White.copy(alpha = 0.70f),
                                // Intermedio: semi blanco.

                                Color.White.copy(alpha = 0.95f)
                                // Abajo: casi blanco completo.
                            )
                        )
                    )
                // Crea un degradado vertical blanco para dar efecto “premium” en la parte inferior.
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // Ocupa toda la pantalla.

                    .padding(horizontal = 22.dp, vertical = 28.dp),
                // Padding general.

                horizontalAlignment = Alignment.CenterHorizontally
                // Centramos contenido horizontalmente.
            ) {
                Spacer(Modifier.height(24.dp))
                // Espacio superior.

                Text(
                    text = "BudgetWise",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold
                )
                // Marca/título.

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Tu control financiero empieza aquí",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 16.sp
                )
                // Subtítulo.

                Spacer(Modifier.height(26.dp))

                val cardShape = RoundedCornerShape(28.dp)
                // Forma redondeada del Card.

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(18.dp, cardShape, clip = false),
                    // Sombra fuerte para look “premium”.

                    shape = cardShape,
                    // Esquinas redondeadas.

                    colors = CardDefaults.cardColors(containerColor = Color.White)
                    // Fondo blanco del Card.
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Login",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F1A2A)
                        )
                        // Título dentro del card.

                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = email,
                            // Valor del email.

                            onValueChange = { email = it; error = null },
                            // Actualiza email y limpia error al escribir.

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            // Estilo “pill”: corners muy grandes + altura fija.

                            placeholder = { Text("Email") },
                            // Placeholder.

                            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                            // Icono email.

                            singleLine = true,
                            // Una sola línea.

                            colors = pillColors(),
                            // Colores personalizados.

                            enabled = !loading
                            // Se deshabilita cuando loading=true.
                        )

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = pass,
                            // Valor password.

                            onValueChange = { pass = it; error = null },
                            // Actualiza password y limpia error al escribir.

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            // Estilo pill.

                            placeholder = { Text("Contraseña") },
                            // Placeholder.

                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            // Icono lock.

                            trailingIcon = {
                                // Botón Mostrar/Ocultar contraseña.

                                TextButton(onClick = { showPass = !showPass }, enabled = !loading) {
                                    Text(if (showPass) "Ocultar" else "Mostrar")
                                }
                            },

                            visualTransformation =
                                if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            // Si showPass=true -> se ve texto normal.
                            // Si showPass=false -> se oculta con puntos.

                            singleLine = true,
                            // Una sola línea.

                            colors = pillColors(),
                            // Colores de pill.

                            enabled = !loading
                            // Se deshabilita si está cargando.
                        )

                        Spacer(Modifier.height(8.dp))

                        TextButton(
                            onClick = { onForgotPassword?.invoke() },
                            // Llama al callback si existe.

                            enabled = !loading && onForgotPassword != null
                            // Solo habilitado si no está cargando y si el callback no es null.
                        ) {
                            Text(
                                text = "Olvidé mi contraseña",
                                color = BudgetBlue,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (error != null) {
                            // Si hay error, lo mostramos.
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = error!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Button(
                            onClick = {
                                // Acción principal: login.

                                val e = email.trim()
                                // Normalizamos email.

                                val p = pass.trim()
                                // Normalizamos password.

                                if (e.isBlank() || p.isBlank()) {
                                    // Validación: ambos obligatorios.
                                    error = "Rellena email y contraseña"
                                    return@Button
                                }

                                loading = true
                                // Bloquea UI y muestra spinner.

                                error = null
                                // Limpia error anterior.

                                scope.launch {
                                    // Corrutina para login sin bloquear UI.

                                    val remoteResult = userRepo.loginRemoteAndUpsertLocal(e, p)
                                    // 1) Intento cloud-first:
                                    // - remote login a Railway
                                    // - upsert local en Room
                                    // - devuelve UserEntity local con remoteUserId guardado

                                    remoteResult
                                        .onSuccess { user ->
                                            // Si login remoto OK:

                                            session.setCurrentUserId(user.localUserId)
                                            // Guardamos localUserId en sesión.

                                            if (!user.remoteUserId.isNullOrBlank()) {
                                                session.setCurrentRemoteUserId(user.remoteUserId!!)
                                                // Guardamos remoteUserId si existe (para operaciones de backend).
                                            }

                                            loading = false
                                            // Quitamos loading.

                                            onLogin()
                                            // Navegamos a HOME (o lo que defina AppNav).
                                        }
                                        .onFailure {
                                            // Si falla login remoto (network/credenciales/backend):

                                            userRepo.loginLocal(e, p)
                                                // 2) Fallback local:
                                                // - compara contra Room
                                                // - permite entrar sin internet si el usuario existe en este dispositivo

                                                .onSuccess { user ->
                                                    session.setCurrentUserId(user.localUserId)
                                                    // Guardamos sesión local.

                                                    if (!user.remoteUserId.isNullOrBlank()) {
                                                        session.setCurrentRemoteUserId(user.remoteUserId!!)
                                                        // Si este usuario ya estaba vinculado, mantenemos remoteUserId.
                                                    }

                                                    loading = false
                                                    // Quitamos loading.

                                                    onLogin()
                                                    // Entramos.
                                                }
                                                .onFailure { ex ->
                                                    // Si también falla local:
                                                    loading = false
                                                    // Quitamos loading.

                                                    error = ex.message ?: "Credenciales incorrectas"
                                                    // Mostramos error (mensaje de excepción o genérico).
                                                }
                                        }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            // Botón ancho completo y alto.

                            shape = RoundedCornerShape(999.dp),
                            // Estilo pill.

                            colors = ButtonDefaults.buttonColors(containerColor = BudgetBlue),
                            // Fondo azul.

                            enabled = !loading
                            // Deshabilitado si loading=true.
                        ) {
                            if (loading) {
                                // Estado “cargando”: spinner + texto "Entrando..."

                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                // Spinner pequeño blanco.

                                Spacer(Modifier.width(10.dp))

                                Text("Entrando…", color = Color.White, fontWeight = FontWeight.SemiBold)
                            } else {
                                // Estado normal: texto “Entrar”.

                                Text(
                                    "Entrar",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Fila con divisores y botón “Crear cuenta” centrado.

                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE5EAF2))
                            // Línea izquierda.

                            TextButton(onClick = onGoToSignUp, enabled = !loading) {
                                // Botón para navegar a registro.
                                Text("Crear cuenta", color = BudgetBlue, fontWeight = FontWeight.SemiBold)
                            }

                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE5EAF2))
                            // Línea derecha.
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                Text(
                    text = "Inicio de sesión seguro (cloud + local)",
                    color = Color(0xFF2D3A4A),
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium)
                )
                // Texto final "branding": resume la filosofía del login (cloud + local).
            }
        }
    }
}