package com.dehesa.budgetwise.ui.screens

// ------------------------------
// IMPORTS
// ------------------------------
// Compose UI: layouts, shapes, modifiers, colores, tipografías, etc.
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
// Iconos Material (flecha atrás, email, candado)
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
// Material3: Scaffold, TopAppBar, Card, TextField, Button, etc.
import androidx.compose.material3.*
import androidx.compose.runtime.*
// Utilidades UI: alineación, clipping, sombras, gradientes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
// Contexto Android para inyectar repos/session manager desde Provider
import androidx.compose.ui.platform.LocalContext
// Texto: peso de fuente + transformación de password
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
// Unidades
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
// Acceso a repositorios y tema
import com.dehesa.budgetwise.data.repository.RepositoryProvider
import com.dehesa.budgetwise.ui.theme.BudgetBlue
// Coroutines para operaciones async (registro)
import kotlinx.coroutines.launch

// Esta pantalla usa APIs experimentales de Material3 (TopAppBar)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpScreen(
    onBackToLogin: () -> Unit, // callback: volver a login
    onSignedUp: () -> Unit     // callback: navegar tras registrarse
) {
    // ------------------------------
    // DEPENDENCIAS (Session + Repo)
    // ------------------------------
    // Contexto actual para construir dependencias con RepositoryProvider
    val context = LocalContext.current
    // SessionManager: guarda IDs de usuario en sesión (local/remote)
    val session = remember { RepositoryProvider.provideSessionManager(context) }
    // UserRepository: registro local y sincronización/creación remota
    val userRepo = remember { RepositoryProvider.provideUserRepository(context) }
    // Scope de Compose para lanzar coroutines ligadas a la composición
    val scope = rememberCoroutineScope()

    // ------------------------------
    // STATE (UI)
    // ------------------------------
    // Campos de entrada
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }

    // Estado de error (mensaje) y carga (spinner + deshabilitar inputs)
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    // Toggles para mostrar/ocultar contraseñas
    var showPass by remember { mutableStateOf(false) }
    var showPass2 by remember { mutableStateOf(false) }

    // ------------------------------
    // ESTILOS / UI THEMING
    // ------------------------------
    // Fondo con gradiente azul (branding)
    val bgBrush = Brush.linearGradient(
        colors = listOf(
            BudgetBlue.copy(alpha = 0.95f),
            Color(0xFF2B5DDE),
            Color(0xFF7CB7FF)
        )
    )

    // Paleta de colores "pill" para los OutlinedTextField
    // Nota: la función está marcada como @Composable porque usa TextFieldDefaults.colors(...)
    @Composable
    fun pillColors() = TextFieldDefaults.colors(
        // Fondo claro en todos los estados
        focusedContainerColor = Color(0xFFF2F5FA),
        unfocusedContainerColor = Color(0xFFF2F5FA),
        disabledContainerColor = Color(0xFFF2F5FA),

        // Texto escrito: negro/azul muy oscuro para buena legibilidad
        focusedTextColor = Color(0xFF0F1A2A),
        unfocusedTextColor = Color(0xFF0F1A2A),
        disabledTextColor = Color(0xFF0F1A2A),

        // Sin línea inferior (estilo limpio tipo "pill")
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,

        // Cursor con color de marca
        cursorColor = BudgetBlue
    )

    // ------------------------------
    // ESTRUCTURA PRINCIPAL
    // ------------------------------
    Scaffold(
        // Importante: el fondo real se pinta en el Box con bgBrush
        containerColor = Color.Transparent,

        // Top bar: solo botón de volver (sin título)
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    // Volver a login
                    IconButton(onClick = onBackToLogin) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                },
                // TopBar transparente para que se integre con el gradiente
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->

        // Contenedor general: fondo + contenido centrado
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(innerPadding)
        ) {

            // Capa extra: degradado blanco en la parte inferior para dar profundidad
            // (ayuda a separar visualmente la Card del fondo)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.00f),
                                Color.White.copy(alpha = 0.70f),
                                Color.White.copy(alpha = 0.95f)
                            )
                        )
                    )
            )

            // Columna principal centrada y con padding global
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(6.dp))

                // Marca / título
                Text(
                    text = "BudgetWise",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(10.dp))

                // Subtítulo / explicación
                Text(
                    text = "Crea tu cuenta y guarda tus movimientos",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 16.sp
                )

                Spacer(Modifier.height(22.dp))

                // ------------------------------
                // CARD PRINCIPAL (FORMULARIO)
                // ------------------------------
                val cardShape = RoundedCornerShape(28.dp)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(18.dp, cardShape, clip = false),
                    shape = cardShape,
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Título del formulario
                        Text(
                            text = "Crear cuenta",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0F1A2A)
                        )

                        Spacer(Modifier.height(16.dp))

                        // ------------------------------
                        // INPUT: EMAIL
                        // ------------------------------
                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                error = null // al escribir, limpia error previo
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            placeholder = { Text("Email") },
                            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                            singleLine = true,
                            colors = pillColors(),
                            enabled = !loading // si está cargando, bloquea inputs
                        )

                        Spacer(Modifier.height(12.dp))

                        // ------------------------------
                        // INPUT: PASSWORD
                        // ------------------------------
                        OutlinedTextField(
                            value = pass,
                            onValueChange = {
                                pass = it
                                error = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            placeholder = { Text("Contraseña") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            // Botón "Mostrar/Ocultar" con TextButton (simple y claro)
                            trailingIcon = {
                                TextButton(
                                    onClick = { showPass = !showPass },
                                    enabled = !loading
                                ) {
                                    Text(if (showPass) "Ocultar" else "Mostrar")
                                }
                            },
                            // Si showPass=true, se ve; si no, se oculta
                            visualTransformation =
                                if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            colors = pillColors(),
                            enabled = !loading
                        )

                        Spacer(Modifier.height(12.dp))

                        // ------------------------------
                        // INPUT: PASSWORD CONFIRMATION
                        // ------------------------------
                        OutlinedTextField(
                            value = pass2,
                            onValueChange = {
                                pass2 = it
                                error = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            placeholder = { Text("Repetir contraseña") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            trailingIcon = {
                                TextButton(
                                    onClick = { showPass2 = !showPass2 },
                                    enabled = !loading
                                ) {
                                    Text(if (showPass2) "Ocultar" else "Mostrar")
                                }
                            },
                            visualTransformation =
                                if (showPass2) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            colors = pillColors(),
                            enabled = !loading
                        )

                        // ------------------------------
                        // ERROR UI
                        // ------------------------------
                        if (error != null) {
                            Spacer(Modifier.height(10.dp))
                            // Muestra el mensaje de error en color del tema (Material3 error)
                            Text(text = error!!, color = MaterialTheme.colorScheme.error)
                        }

                        Spacer(Modifier.height(14.dp))

                        // ------------------------------
                        // CTA: CREAR CUENTA
                        // ------------------------------
                        Button(
                            onClick = {
                                // Limpia espacios en extremos (input hygiene)
                                val e = email.trim()
                                val p1 = pass.trim()
                                val p2 = pass2.trim()

                                // Validaciones mínimas antes de tocar repo
                                when {
                                    e.isBlank() -> error = "Email obligatorio"
                                    p1.length < 4 -> error = "Contraseña demasiado corta"
                                    p1 != p2 -> error = "Las contraseñas no coinciden"
                                    else -> {
                                        // Entramos en modo loading: bloquea UI y muestra spinner
                                        loading = true

                                        // Registro async en coroutine
                                        scope.launch {
                                            val result = userRepo.registerLocal(e, p1)

                                            // Result<T>: onSuccess / onFailure
                                            result
                                                .onSuccess { user ->
                                                    // Guarda usuario local en sesión
                                                    session.setCurrentUserId(user.localUserId)

                                                    // Intento de asegurar usuario remoto (sin bloquear navegación)
                                                    // (Se lanza otra coroutine para no cortar el flujo)
                                                    scope.launch {
                                                        userRepo.ensureRemoteUser(user.localUserId)
                                                            .onSuccess { rid ->
                                                                session.setCurrentRemoteUserId(rid)
                                                            }
                                                    }

                                                    // Fin de loading y navegación
                                                    loading = false
                                                    onSignedUp()
                                                }
                                                .onFailure { ex ->
                                                    // Fin de loading y pinta error de backend/repo
                                                    loading = false
                                                    error = ex.message ?: "No se pudo crear la cuenta"
                                                }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BudgetBlue),
                            enabled = !loading
                        ) {
                            // Estado visual dentro del botón: spinner + texto o solo texto
                            if (loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "Creando…",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    "Crear cuenta",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // ------------------------------
                        // LINK: YA TENGO CUENTA
                        // ------------------------------
                        TextButton(onClick = onBackToLogin, enabled = !loading) {
                            Text("Ya tengo cuenta", color = BudgetBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Nota de producto: comunica el enfoque offline-first
                Text(
                    text = "Cuenta local (offline-first)",
                    color = Color(0xFF2D3A4A),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}