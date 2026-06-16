# BudgetWise App

Aplicación Android de finanzas personales para registrar ingresos, gastos, consultar reportes y mantener el control financiero desde una interfaz sencilla.

BudgetWise está planteado como un producto móvil realista: una app donde el usuario puede iniciar sesión, registrar movimientos financieros, visualizar su saldo, analizar sus gastos por categoría y trabajar con persistencia local incluso si la conexión remota falla.

Este repositorio contiene la **app Android** del ecosistema BudgetWise.  
El backend propio se encuentra en un repositorio separado:

**Backend repository:** [BudgetWise-Backend](https://github.com/AlejandroDehesa/BudgetWise-Backend)

---

## Contexto del proyecto

BudgetWise nace como una aplicación de gestión financiera personal enfocada en resolver un problema claro: entender el dinero diario sin depender de herramientas complejas.

El objetivo es que el usuario pueda:

- crear una cuenta;
- iniciar sesión;
- registrar ingresos;
- registrar gastos;
- consultar su saldo total;
- revisar ingresos y gastos;
- filtrar movimientos por periodo;
- ver reportes por categoría;
- trabajar con datos locales;
- sincronizar con un backend propio cuando sea posible.

El valor principal del proyecto está en conectar:

```txt
Producto móvil → Persistencia local → API backend → Evolución futura
```

No es solo una interfaz: es una app mobile con datos, navegación, persistencia, sesión y comunicación real con una API REST.

---

## Descripción breve

BudgetWise es una app Android construida con **Kotlin** y **Jetpack Compose**.  
Utiliza **Room** como base de datos local, **Retrofit** para comunicarse con el backend y una arquitectura simple basada en pantallas, repositorios, DAOs, entidades y fuentes de datos remotas.

La app sigue un enfoque **offline-first**:

1. Los datos se guardan primero en local.
2. La interfaz responde de forma inmediata.
3. La sincronización remota se intenta como proceso best-effort.
4. Si el backend falla o no hay internet, la app sigue funcionando con Room.

---

## Tech Stack

| Área | Tecnología |
|---|---|
| Plataforma | Android |
| Lenguaje principal | Kotlin |
| UI | Jetpack Compose |
| Diseño visual | Material 3 |
| Navegación | Navigation Compose |
| Persistencia local | Room / SQLite |
| Red | Retrofit |
| Cliente HTTP | OkHttp |
| JSON | Gson Converter |
| Sesión | SharedPreferences |
| Backend | FastAPI |
| Build system | Gradle Kotlin DSL |
| Arquitectura | Repository pattern + offline-first |

---

## Funcionalidades principales

### Autenticación

- Pantalla de login.
- Pantalla de registro.
- Pantalla de recuperación de contraseña.
- Auto-login si existe sesión guardada.
- Login remoto contra backend.
- Fallback local si falla la red.
- Gestión de sesión con `localUserId` y `remoteUserId`.

### Finanzas personales

- Registrar ingresos.
- Registrar gastos.
- Categorizar movimientos.
- Añadir importe, categoría, fecha y nota.
- Visualizar saldo total.
- Ver resumen de ingresos y gastos.
- Listar movimientos ordenados.
- Filtrar por hoy, últimos 7 días, últimos 30 días o todo.

### Reportes

- Resumen de ingresos.
- Resumen de gastos.
- Balance por periodo.
- Top categorías de gasto.
- Barras proporcionales por categoría.
- Últimos movimientos.

### Persistencia y sincronización

- Guardado local con Room.
- Datos asociados al usuario local.
- Vinculación con usuario remoto.
- Sincronización con backend Railway.
- Push local → servidor.
- Pull servidor → local.
- Fallback local si la sincronización falla.

---

## Arquitectura general

```txt
Jetpack Compose UI
        ↓
Navigation Compose
        ↓
Screens
        ↓
RepositoryProvider
        ↓
Repositories
        ↓
Room DAOs / RemoteDataSource
        ↓
SQLite local / FastAPI backend
```

Flujo principal de datos:

```txt
Usuario
  ↓
Pantalla Compose
  ↓
Repository
  ↓
Room local
  ↓
Retrofit / OkHttp
  ↓
FastAPI backend
  ↓
Base de datos remota
```

---

## Arquitectura de la app

```txt
app/src/main/java/com/dehesa/budgetwise/
│
├── MainActivity.kt
│
├── navigation/
│   ├── AppNav.kt
│   └── Routes.kt
│
├── data/
│   ├── local/
│   │   ├── BudgetWiseDatabase.kt
│   │   ├── TransactionDao.kt
│   │   ├── TransactionEntity.kt
│   │   ├── UserDao.kt
│   │   ├── UserEntity.kt
│   │   └── InMemoryStore.kt
│   │
│   ├── remote/
│   │   ├── ApiClient.kt
│   │   ├── BudgetWiseApi.kt
│   │   ├── RemoteDataSource.kt
│   │   └── dto/
│   │
│   ├── repository/
│   │   ├── RepositoryProvider.kt
│   │   ├── TransactionRepository.kt
│   │   └── UserRepository.kt
│   │
│   └── session/
│       └── SessionManager.kt
│
└── ui/
    ├── screens/
    ├── components/
    └── theme/
```

---

## Flujo de producto

### 1. Login

El usuario inicia sesión desde una pantalla visualmente cuidada.  
La app intenta primero autenticación remota contra el backend. Si falla, intenta login local para mantener la experiencia offline.

```txt
LoginScreen → UserRepository → RemoteDataSource / Room → SessionManager
```

### 2. Registro

El usuario puede crear cuenta desde la app.  
La cuenta se guarda localmente y se intenta vincular con el backend para obtener un `remoteUserId`.

### 3. Home financiera

La pantalla principal centraliza:

- saldo total;
- ingresos;
- gastos;
- botones rápidos;
- filtros temporales;
- gastos por categoría;
- lista de movimientos;
- sincronización manual.

### 4. Añadir gasto / ingreso

Los formularios permiten crear movimientos con:

- importe;
- categoría;
- nota;
- fecha;
- tipo de movimiento.

La app guarda primero en memoria y Room para dar respuesta inmediata, y después intenta sincronizar con el backend.

### 5. Reportes

La pantalla de reportes permite analizar movimientos por rango temporal y visualizar categorías de gasto con barras proporcionales.

---

## Offline-first

BudgetWise está diseñada para funcionar aunque el backend no esté disponible.

La estrategia es:

```txt
1. Mostrar datos locales desde Room.
2. Permitir crear movimientos localmente.
3. Intentar sincronización remota en segundo plano.
4. Si la red falla, no bloquear la experiencia.
5. Mantener la sesión local disponible.
```

Esto permite que la app no dependa completamente de internet para ser usable.

---

## Sincronización con backend

La app se comunica con un backend propio desplegado en Railway.

Endpoints consumidos desde Android:

| Método | Endpoint | Uso |
|---|---|---|
| POST | `/auth/signup` | Crear usuario remoto |
| POST | `/auth/login` | Login remoto |
| POST | `/auth/reset-password` | Reset de contraseña |
| GET | `/users/{userId}/transactions` | Obtener transacciones del usuario |
| POST | `/users/{userId}/transactions` | Crear o actualizar transacción |
| DELETE | `/users/{userId}/transactions/{txId}` | Eliminar transacción |

La comunicación se hace mediante Retrofit y DTOs específicos para entrada y salida de datos.

---

## Modelo local

### UserEntity

```txt
localUserId    string    ID local del usuario en Room
username       string    Email / nombre de usuario
password       string    Contraseña local en modo demo
createdAt      long      Fecha de creación
updatedAt      long      Última actualización
remoteUserId   string?   ID del usuario en backend
syncStatus     string    Estado de sincronización
```

### TransactionEntity

```txt
id             string    ID de la transacción
type           string    INGRESO o GASTO
amount         double    Importe
category       string    Categoría
note           string    Nota opcional
date           string    Fecha
localUserId    string    Usuario propietario local
```

---

## Decisiones técnicas

### Kotlin + Jetpack Compose

Se usa Compose para construir una UI moderna, declarativa y más fácil de mantener que una interfaz XML tradicional.

### Room como fuente local

Room permite mantener datos en el dispositivo, asociarlos a usuarios y trabajar con la app aunque no haya conexión.

### Repository pattern

Los repositorios separan la UI de la persistencia y de la red.  
Esto hace que la app sea más clara, más escalable y más fácil de defender técnicamente.

### Retrofit para backend

Retrofit permite consumir el backend FastAPI mediante una interfaz limpia y tipada.

### SessionManager

La sesión se gestiona con SharedPreferences, guardando:

```txt
localUserId
remoteUserId
```

Esto permite diferenciar entre el usuario local de Room y el usuario remoto del backend.

### Sin Hilt por ahora

La app usa un `RepositoryProvider` como service locator simple.  
Es una decisión intencional para mantener el proyecto entendible y evitar sobreingeniería en la primera versión.

---

## Instalación y ejecución

### 1. Clonar el repositorio

```bash
git clone https://github.com/AlejandroDehesa/Budget-Wise-App.git
cd Budget-Wise-App
```

### 2. Abrir en Android Studio

Abre el proyecto desde Android Studio y deja que Gradle sincronice las dependencias.

### 3. Ejecutar la app

Selecciona un emulador o dispositivo físico y pulsa:

```txt
Run ▶
```

### 4. Requisitos aproximados

- Android Studio actualizado.
- JDK compatible con Java 11.
- SDK Android configurado.
- Conexión a internet para probar login/sync remoto.
- Emulador o dispositivo con Android 8.0+ aproximadamente.

---

## Configuración del backend

La app apunta al backend desplegado en Railway:

```txt
https://budgetwise-backend-production.up.railway.app
```

La URL del backend se encuentra configurada dentro del proyecto Android.

Repositorio del backend:

```txt
https://github.com/AlejandroDehesa/BudgetWise-Backend
```

---

## Pantallas principales

BudgetWise incluye las siguientes pantallas:

- Login.
- Crear cuenta.
- Recuperar contraseña.
- Home financiera.
- Añadir gasto.
- Añadir ingreso.
- Reportes.
- Ajustes.

El flujo principal está organizado mediante Navigation Compose.

---

## Qué demuestra este proyecto

BudgetWise demuestra capacidad para construir una app mobile con producto, datos y backend real.

A nivel técnico, el proyecto muestra:

- desarrollo Android moderno;
- uso de Kotlin;
- UI con Jetpack Compose;
- navegación entre pantallas;
- persistencia local con Room;
- operaciones CRUD;
- modelado de entidades;
- gestión de sesión;
- consumo de API REST;
- integración con backend propio;
- enfoque offline-first;
- sincronización best-effort;
- pensamiento de producto;
- evolución técnica realista.

Dentro del portfolio, BudgetWise refuerza un perfil capaz de trabajar no solo backend, sino también producto móvil, estructura de datos, interfaz y comunicación cliente-servidor.

---

## Estado actual

BudgetWise App se encuentra en una versión **MVP funcional**.

La app ya permite registrar y visualizar movimientos financieros, trabajar con persistencia local y comunicarse con el backend propio.

No debe presentarse todavía como una app bancaria final ni como una solución financiera de producción.  
Es una base sólida de portfolio preparada para evolucionar.

---

## Limitaciones actuales

Esta versión mantiene algunas decisiones simples para priorizar claridad y avance:

- autenticación en modo demo;
- contraseñas locales todavía sin cifrado;
- backend con autenticación básica;
- logging HTTP activo para depuración;
- migración destructiva de Room durante desarrollo;
- sin Hilt/Dagger;
- sin suite completa de tests;
- sin publicación en Play Store;
- sincronización todavía simple;
- sin Open Banking implementado;
- sin IA financiera implementada todavía.

Estas limitaciones están identificadas y forman parte del roadmap.

---

## Roadmap

Próximas mejoras previstas:

- Terminar una versión estable completa.
- Mejorar seguridad de autenticación.
- Añadir hashing/cifrado donde corresponda.
- Mejorar el sistema de sincronización.
- Añadir estados de carga y error más refinados.
- Añadir tests unitarios e instrumentados.
- Sustituir migración destructiva por migraciones reales.
- Añadir ViewModels de forma más completa.
- Integrar Hilt si el proyecto crece.
- Añadir reglas financieras inteligentes.
- Añadir análisis automático de hábitos.
- Preparar una futura integración con Open Banking.
- Mejorar documentación de despliegue app + backend.
- Generar release APK documentada.

---

## Repositorios relacionados

- **BudgetWise App:** [Budget-Wise-App](https://github.com/AlejandroDehesa/Budget-Wise-App)
- **BudgetWise Backend:** [BudgetWise-Backend](https://github.com/AlejandroDehesa/BudgetWise-Backend)

---

## Autor

**Alejandro Dehesa Delgado**

Desarrollador Software Junior enfocado en Android, backend, APIs REST, datos e inteligencia artificial aplicada.

BudgetWise forma parte de mi portfolio como proyecto mobile + backend: una app de finanzas personales con producto, persistencia local, arquitectura clara y evolución técnica realista.
