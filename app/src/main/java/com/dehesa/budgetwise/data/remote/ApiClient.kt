package com.dehesa.budgetwise.data.remote
// Paquete de la capa remota (API). Aquí se configura Retrofit/OkHttp para hablar con el backend.

import okhttp3.OkHttpClient
// Cliente HTTP base de OkHttp. Retrofit lo usa por debajo para hacer las requests.

import okhttp3.logging.HttpLoggingInterceptor
// Interceptor que permite loguear requests/responses en Logcat (muy útil para debug).

import retrofit2.Retrofit
// Librería que genera implementaciones de interfaces (BudgetWiseApi) para consumir REST fácilmente.

import retrofit2.converter.gson.GsonConverterFactory
// Convertidor para serializar/deserializar JSON usando Gson (DTO <-> JSON).

object ApiClient {
    // Objeto singleton: hay un único ApiClient en toda la app.
    // Su responsabilidad es construir el Retrofit configurado y devolver una instancia de BudgetWiseApi.

    private const val BASE_URL = "https://budgetwise-backend-production.up.railway.app/"
    // URL base del backend (Railway). Todas las rutas de BudgetWiseApi se concatenan a esta base.
    // Importante: debe acabar con "/" para que Retrofit resuelva bien paths relativos.

    fun create(): BudgetWiseApi {
        // Construye y devuelve la implementación de la interfaz BudgetWiseApi
        // configurada con logging + Gson converter.

        val log = HttpLoggingInterceptor().apply {
            // Creamos un interceptor de logging.
            level = HttpLoggingInterceptor.Level.BODY
            // Nivel BODY: imprime
            // - URL, headers
            // - body de request
            // - body de response
            // Muy útil para depurar, pero en producción puede ser "ruidoso" y exponer datos sensibles.
        }

        val ok = OkHttpClient.Builder()
            // Builder para configurar OkHttp (interceptores, timeouts, cachés, etc.).
            .addInterceptor(log)
            // Añadimos el interceptor de logging para que cada request/respuesta se vea en Logcat.
            .build()
        // Construimos el OkHttpClient final.

        return Retrofit.Builder()
            // Builder de Retrofit para configurar la capa HTTP.

            .baseUrl(BASE_URL)
            // Indicamos la base URL donde está desplegado el backend.

            .client(ok)
            // Indicamos a Retrofit que use nuestro OkHttpClient (con logging activado).

            .addConverterFactory(GsonConverterFactory.create())
            // Añadimos el converter de Gson:
            // - Convierte automáticamente objetos Kotlin (DTOs) a JSON en requests.
            // - Convierte JSON a objetos Kotlin en responses.

            .build()
            // Construye el objeto Retrofit final.

            .create(BudgetWiseApi::class.java)
        // Genera una implementación de la interfaz BudgetWiseApi en tiempo de ejecución.
        // A partir de aquí puedes llamar a funciones como api.login(), api.signup(), etc.
    }
}