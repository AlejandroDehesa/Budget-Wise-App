package com.dehesa.budgetwise.navigation
// Paquete de navegación de la app.
// Aquí se define el grafo de navegación (NavHost) con todas las pantallas (composables)
// y las transiciones entre ellas mediante rutas (Routes).

import androidx.compose.runtime.Composable
// Anotación/Tipo base de Compose para funciones UI declarativas.

import androidx.navigation.compose.NavHost
// Composable que contiene el grafo de navegación principal.

import androidx.navigation.compose.composable
// Función para declarar destinos dentro del NavHost.

import androidx.navigation.compose.rememberNavController
// Crea y recuerda el NavController (controla el stack de pantallas).

import com.dehesa.budgetwise.ui.screens.AddExpenseScreen
// Pantalla para añadir un gasto.

import com.dehesa.budgetwise.ui.screens.AddIncomeScreen
// Pantalla para añadir un ingreso.

import com.dehesa.budgetwise.ui.screens.HomeScreen
// Pantalla principal donde se listan transacciones y accesos a otras pantallas.

import com.dehesa.budgetwise.ui.screens.LoginScreen
// Pantalla de login (cloud-first + fallback local según tu arquitectura).

import com.dehesa.budgetwise.ui.screens.ReportsScreen
// Pantalla de informes/resúmenes (si aplica).

import com.dehesa.budgetwise.ui.screens.ResetPasswordScreen
// Pantalla de reseteo de contraseña (local + best-effort remoto según implementación).

import com.dehesa.budgetwise.ui.screens.SettingsScreen
// Pantalla de ajustes (muestra usuario, reset/demo, logout, etc.).

import com.dehesa.budgetwise.ui.screens.SignUpScreen
// Pantalla de registro (local-first + link remoto best-effort).

@Composable
fun AppNav() {
    // Composable raíz de navegación. Se suele llamar desde MainActivity.
    // Define:
    // - NavController (stack)
    // - NavHost (grafo)
    // - startDestination (primera pantalla)

    val navController = rememberNavController()
    // Creamos el NavController y lo recordamos para que no se recree en recomposiciones.

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
        // La pantalla inicial declarada es LOGIN.
        // OJO: aunque start sea LOGIN, dentro de LoginScreen puedes tener auto-login
        // (si SessionManager.isLoggedIn() es true) y navegar directo a HOME.
    ) {
        // Bloque donde se declaran todos los destinos (routes) del grafo.

        composable(Routes.LOGIN) {
            // Destino: pantalla de Login.

            LoginScreen(
                onLogin = {
                    // Callback que LoginScreen invoca cuando login fue correcto.
                    navController.navigate(Routes.HOME) {
                        // Navegamos a HOME.

                        popUpTo(Routes.LOGIN) { inclusive = true }
                        // popUpTo + inclusive=true:
                        // - Elimina LOGIN del backstack.
                        // Resultado: al entrar en HOME, si el usuario pulsa atrás,
                        // no vuelve a LOGIN (evita volver a login tras loguearte).
                    }
                },

                onGoToSignUp = { navController.navigate(Routes.SIGNUP) },
                // Si el usuario pulsa "Crear cuenta", navegamos a SIGNUP.

                onForgotPassword = { navController.navigate(Routes.RESET_PASSWORD) }
                // Si pulsa "Olvidé contraseña", navegamos a RESET_PASSWORD.
            )
        }

        composable(Routes.SIGNUP) {
            // Destino: pantalla de registro.

            SignUpScreen(
                onBackToLogin = { navController.popBackStack() },
                // Si el usuario quiere volver, hacemos pop (volver a la pantalla anterior: LOGIN).

                onSignedUp = {
                    // Callback cuando el registro terminó con éxito (local-first).
                    navController.navigate(Routes.HOME) {
                        // Navegamos a HOME.

                        popUpTo(Routes.LOGIN) { inclusive = true }
                        // Igual que en login:
                        // quitamos LOGIN del stack para que al volver atrás no reaparezca.
                        // (Según el stack actual, puede limpiar la ruta de login).
                    }
                }
            )
        }

        composable(Routes.RESET_PASSWORD) {
            // Destino: pantalla de reset de contraseña.

            ResetPasswordScreen(
                onBack = { navController.popBackStack() }
                // Botón atrás -> vuelve a la pantalla anterior (normalmente LOGIN).
            )
        }

        composable(Routes.HOME) {
            // Destino: pantalla principal (Home).

            HomeScreen(
                onAddExpense = { navController.navigate(Routes.ADD_EXPENSE) },
                // Acción para ir a añadir gasto.

                onAddIncome = { navController.navigate(Routes.ADD_INCOME) },
                // Acción para ir a añadir ingreso.

                onReports = { navController.navigate(Routes.REPORTS) },
                // Acción para ir a pantalla de informes.

                onSettings = { navController.navigate(Routes.SETTINGS) }
                // Acción para ir a ajustes.
            )
        }

        composable(Routes.ADD_EXPENSE) {
            // Destino: añadir gasto.

            AddExpenseScreen(onSaved = { navController.popBackStack() })
            // Cuando se guarda el gasto, se hace popBackStack para volver a HOME.
            // (Así HOME se re-muestra y, según tu lógica, refresca lista de transacciones).
        }

        composable(Routes.ADD_INCOME) {
            // Destino: añadir ingreso.

            AddIncomeScreen(onSaved = { navController.popBackStack() })
            // Igual: al guardar, volvemos atrás a HOME.
        }

        composable(Routes.REPORTS) {
            // Destino: informes.

            ReportsScreen(onBack = { navController.popBackStack() })
            // Botón atrás -> vuelve al destino anterior (normalmente HOME).
        }

        composable(Routes.SETTINGS) {
            // Destino: ajustes.

            SettingsScreen(
                onBack = { navController.popBackStack() },
                // Volver atrás -> HOME.

                onLogout = {
                    // Callback de logout: SettingsScreen lo llama cuando el usuario cierra sesión.
                    navController.navigate(Routes.LOGIN) {
                        // Navegamos a LOGIN.

                        popUpTo(Routes.HOME) { inclusive = true }
                        // popUpTo HOME inclusive:
                        // - Elimina HOME del backstack (y por extensión, lo anterior hasta HOME según stack)
                        // Resultado: evita volver a HOME con botón atrás tras logout.
                        // Esto es un "logout limpio" a nivel navegación.
                    }
                }
            )
        }
    }
}