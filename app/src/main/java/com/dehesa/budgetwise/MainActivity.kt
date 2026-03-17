package com.dehesa.budgetwise

// ------------------------------
// IMPORTS
// ------------------------------
// Activity base + setContent para Compose
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

// Layouts Compose
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding

// Material3 Scaffold
import androidx.compose.material3.Scaffold

// SideEffect: ejecutar efectos en el mundo Android cuando Compose compone
import androidx.compose.runtime.SideEffect

// Modifier + conversión de Color a ARGB para Window
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb

// Para acceder a la View actual (necesario para insets controller)
import androidx.compose.ui.platform.LocalView

// WindowCompat: controlar insets y apariencia de status bar
import androidx.core.view.WindowCompat

// Navegación de la app (NavHost / rutas)
import com.dehesa.budgetwise.navigation.AppNav

// Tema/colores
import com.dehesa.budgetwise.ui.theme.BudgetBlue
import com.dehesa.budgetwise.ui.theme.BudgetWiseTheme

// ------------------------------
// MAIN ACTIVITY
// ------------------------------
// Punto de entrada Android: aquí se monta todo el árbol Compose
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // setContent: inicia Compose en esta Activity
        setContent {

            // Aplica el tema Material3 de la app (colores, tipografías, etc.)
            BudgetWiseTheme {

                // ------------------------------
                // ACCESO A WINDOW / STATUS BAR
                // ------------------------------
                // View actual de Compose para obtener el WindowInsetsController
                val view = LocalView.current

                // Obtienes la Activity desde el contexto de la view
                // (se hace para tocar activity.window desde Compose)
                val activity = view.context as android.app.Activity

                // SideEffect: se ejecuta después de cada recomposición exitosa
                // Ideal para cambios "one-way" en Window (status bar, insets, etc.)
                SideEffect {

                    // Ajuste de insets del sistema:
                    // true => el sistema reserva espacio para status bar / nav bar automáticamente
                    // (evita solapes o huecos raros en muchos casos)
                    WindowCompat.setDecorFitsSystemWindows(activity.window, true)

                    // Colorea la status bar con el azul de marca
                    activity.window.statusBarColor = BudgetBlue.toArgb()

                    // Controla el color de los iconos de la status bar:
                    // false => iconos claros (blancos) para fondo oscuro
                    val controller = WindowCompat.getInsetsController(activity.window, view)
                    controller.isAppearanceLightStatusBars = false
                }

                // ------------------------------
                // ESTRUCTURA UI RAÍZ
                // ------------------------------
                // Scaffold da estructura base (slots: topBar, bottomBar, etc.)
                // Aquí lo usas solo para manejar innerPadding.
                Scaffold { innerPadding ->

                    // Box que aplica el padding del Scaffold (respeta barras/slots)
                    Box(modifier = Modifier.padding(innerPadding)) {

                        // AppNav: tu grafo de navegación (NavHost)
                        // Aquí se renderizan las pantallas según ruta
                        AppNav()
                    }
                }
            }
        }
    }
}