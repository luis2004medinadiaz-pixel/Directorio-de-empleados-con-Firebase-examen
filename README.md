# Directorio de Empleados con Firebase

Aplicación Android **nativa en Java** que implementa un directorio de empleados con:

- **Firebase Authentication** (correo y contraseña).
- **Firebase Realtime Database** (CRUD completo en tiempo real).
- **Mapa con marcadores** por empleado (nombre y cargo al tocar el marcador).

Proyecto de examen / práctica de la clase de Desarrollo de Aplicaciones Móviles.

| Dato | Valor |
|---|---|
| Paquete | `com.uth.directorioempleados` |
| `minSdk` | 24 (Android 7.0) |
| `targetSdk` / `compileSdk` | 36 |
| Lenguaje | Java 17 |
| Gradle / AGP | 9.6.0 / 9.4.1 |
| Firebase BOM | 35.3.0 (`auth` + `database`) |
| Mapa | OpenStreetMap con **osmdroid** (por defecto) · **Google Maps** incluido como variante |

---

## 1. Criterios de evaluación cubiertos

| Criterio | Puntos | Dónde está |
|---|---|---|
| Inicio de sesión con Firebase Auth, mensaje de error y cerrar sesión | 1.0 | `ui/LoginActivity.java`, `util/AuthErrorMessages.java`, menú **⋮ → Cerrar sesión** en `ui/MainActivity.java` |
| Crear registro con id único | 0.5 | `data/EmpleadoRepository.java` → `crear()` con `push().getKey()` |
| Listar registros | 0.5 | `EmpleadoRepository.escuchar()` + `EmpleadoAdapter` (RecyclerView en vivo) |
| Editar registro | 0.5 | `EmpleadoRepository.actualizar()` (mismo id, `setValue`) |
| Eliminar registro | 0.5 | `EmpleadoRepository.eliminar()` con diálogo de confirmación |
| Persistencia y cambios visibles | (incluido) | `addValueEventListener`: la lista y el mapa se actualizan solos |
| Reglas: solo usuarios autenticados leen/escriben | 0.5 | `firebase/database.rules.json` (`"auth != null"`) |
| Validación de campos antes de guardar | 0.5 | Reglas `.validate` + `ui/EmpleadoFormActivity.java` |
| Marcadores con las coordenadas guardadas | 1.0 | `ui/MapaActivity.java` (osmdroid) / `ui/MapaGoogleActivity.java` |
| Identificar al empleado por nombre al tocar el marcador | 0.5 | Ventana de información con **nombre**, cargo y coordenadas |

### Modelo de datos

```
empleados
└── {empleadoId}            ← id único generado por push()
    ├── id: String          ← mismo id de la clave
    ├── nombre: String      ← obligatorio, 1–80 caracteres
    ├── cargo: String       ← obligatorio, 1–80 caracteres
    ├── latitud: Number     ← entre -90 y 90
    └── longitud: Number    ← entre -180 y 180
```

---

## 2. Configuración de Firebase (paso a paso)

> Este repositorio ya incluye un `google-services.json` funcional del proyecto
> `directorio-empleados-da5e4`. Los pasos siguientes sirven para **crear tu propia
> configuración desde cero** o para replicar el proyecto en otra cuenta.

### 2.1 Crear el proyecto en Firebase

1. Entra a <https://console.firebase.google.com> e inicia sesión con tu cuenta de Google.
2. Pulsa **Crear un proyecto** (por ejemplo `directorio-empleados`).
3. Puedes desactivar Google Analytics (no se usa). Pulsa **Crear proyecto**.

### 2.2 Registrar la app Android

1. En la página principal del proyecto pulsa el ícono **Android** (o **Agregar app → Android**).
2. **Nombre del paquete:** `com.uth.directorioempleados` (debe ser exacto).
3. Apodo: `Directorio Empleados`. El **SHA-1 no es necesario** para este examen.
4. Pulsa **Registrar app** y **descarga `google-services.json`**.
5. Copia ese archivo en:

```
DirectorioEmpleados/app/google-services.json
```

> Importante: descarga el archivo **después** de crear la Realtime Database (paso 2.4),
> porque así incluye la clave `firebase_url`.

### 2.3 Habilitar el inicio de sesión con correo y contraseña

1. Menú **Compilación (Build) → Authentication** → **Comenzar**.
2. Pestaña **Sign-in method** (Métodos de acceso) → habilita **Correo electrónico/Contraseña**.
3. Pestaña **Users (Usuarios)** → **Agregar usuario**. Crea el usuario de prueba:

| Correo | Contraseña |
|---|---|
| `admin@directorio.com` | `123456` |

> La app no tiene pantalla de registro: los usuarios se crean aquí.

### 2.4 Crear la Realtime Database

1. Menú **Compilación (Build) → Realtime Database** → **Crear base de datos**.
2. Ubicación: la que ofrezca por defecto (por ejemplo `us-central1`).
3. Seguridad: elige **Comenzar en modo bloqueado** (las reglas se publican en el paso 2.5).
4. Vuelve a **Configuración del proyecto → tu app Android** y **descarga de nuevo**
   `google-services.json` para que contenga la URL de la base. Reemplaza el archivo anterior.

### 2.5 Publicar las reglas de seguridad

1. En **Realtime Database** abre la pestaña **Reglas**.
2. Pega el contenido de [`firebase/database.rules.json`](firebase/database.rules.json):

```json
{
  "rules": {
    ".read": "auth != null",
    ".write": "auth != null",
    "empleados": {
      "$empleadoId": {
        "id":       { ".validate": "newData.isString() && newData.val().length > 0" },
        "nombre":   { ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 80" },
        "cargo":    { ".validate": "newData.isString() && newData.val().length > 0 && newData.val().length <= 80" },
        "latitud":  { ".validate": "newData.isNumber() && newData.val() >= -90 && newData.val() <= 90" },
        "longitud": { ".validate": "newData.isNumber() && newData.val() >= -180 && newData.val() <= 180" },
        "$otro":    { ".validate": false }
      }
    }
  }
}
```

3. Pulsa **Publicar**.

Con esto:
- **Sin sesión** cualquier lectura/escritura devuelve `Permission denied` (401).
- **Con sesión** se permite leer y escribir, pero solo si el registro cumple la validación.

### 2.6 Cargar los tres empleados de prueba

**Opción A — desde la consola (recomendada):**

1. **Realtime Database → Datos** → menú **⋮ → Importar JSON**.
2. Selecciona [`firebase/empleados.json`](firebase/empleados.json) e impórtalo en la **raíz**
   (el archivo ya contiene el nodo `empleados`).

**Opción B — desde la app:**

1. Inicia sesión y abre el menú **⋮ → Cargar datos de prueba**.
2. Inserta/actualiza los mismos tres registros con claves fijas: `emp-carlos`, `emp-ana`, `emp-luis`.

---

## 3. Configuración de Google Maps

### 3.1 Situación del proyecto

La app **funciona sin API Key ni facturación** porque el mapa por defecto usa
**OpenStreetMap (osmdroid)**: `ui/MapaActivity.java` y `res/layout/activity_mapa.xml`.

La versión con **Google Maps** está incluida y lista: `ui/MapaGoogleActivity.java` y
`res/layout/activity_mapa_google.xml`. Solo hay que activarla (paso 3.4).

### 3.2 Habilitar Maps SDK for Android

1. Entra a <https://console.cloud.google.com> con **la misma cuenta** de Firebase.
2. Arriba, selecciona el proyecto de Firebase (por ejemplo `directorio-empleados-da5e4`).
3. Si Google lo pide, **vincula una cuenta de facturación** (Google Maps Platform la exige
   incluso para el nivel gratuito). Para un proyecto de clase el consumo es mínimo.
4. Menú **APIs y servicios → Biblioteca** → busca **Maps SDK for Android** → **Habilitar**.

### 3.3 Crear la API Key

1. Menú **APIs y servicios → Credenciales** → **Crear credenciales → Clave de API**.
2. Copia la clave generada.
3. (Recomendado) **Editar clave → Restricciones de aplicación → Apps para Android**:
   - Nombre del paquete: `com.uth.directorioempleados`
   - Huella SHA-1 de tu equipo (`keytool -list -v -keystore %USERPROFILE%\.android\debug.keystore -alias androiddebugkey -storepass android`).
4. (Recomendado) **Restricciones de API** → limita a *Maps SDK for Android*.

### 3.4 Activar la variante Google Maps en el proyecto

1. Reemplaza el valor en `app/src/main/AndroidManifest.xml`:

```xml
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="TU_API_KEY_AQUI" />
```

2. Declara la actividad en `AndroidManifest.xml`, dentro de `<application>`:

```xml
<activity
    android:name=".ui.MapaGoogleActivity"
    android:exported="false" />
```

3. En `ui/MainActivity.java`, cambia:

```java
startActivity(new Intent(this, MapaActivity.class));
```

por:

```java
startActivity(new Intent(this, MapaGoogleActivity.class));
```

4. **Build → Rebuild Project** y ejecuta.

> Si el mapa de Google sale en blanco: revisa que el SDK esté habilitado, que la clave sea
> correcta y que la app tenga internet. Logs útiles: `adb logcat | findstr "Google Maps Android API"`.

---

## 4. Abrir y ejecutar el proyecto

1. **File → Open** → selecciona la carpeta `DirectorioEmpleados`.
2. Espera a que Gradle sincronice (usa el **JDK incluido en Android Studio**; el proyecto
   está compilado con Java 17).
3. Conecta tu teléfono por USB con **Depuración USB** activa, o inicia un emulador (API 24+).
4. Pulsa **Run ▶**.
5. Inicia sesión con `admin@directorio.com` / `123456`.

### Compilar desde la terminal

```bat
gradlew.bat :app:assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

---

## 5. Uso de la app

| Acción | Cómo |
|---|---|
| Listar | Se muestran todos los empleados ordenados por nombre, en tiempo real |
| Crear | Botón flotante **+** → llenar nombre, cargo, latitud, longitud → **Guardar** |
| Editar | Ícono de lápiz en la tarjeta del empleado |
| Eliminar | Ícono de basurero → confirmar |
| Ver mapa | Ícono de mapa en la barra superior o menú **⋮ → Ver mapa** |
| Identificar empleado | Toca un marcador → ventana con **nombre**, cargo y coordenadas |
| Datos de prueba | Menú **⋮ → Cargar datos de prueba** |
| Cerrar sesión | Menú **⋮ → Cerrar sesión** |

### Validaciones que verás

- Nombre o cargo vacío → mensaje en el campo y Snackbar.
- Latitud fuera de -90..90 o longitud fuera de -180..180 → mensaje en el campo.
- Texto no numérico en coordenadas → mensaje de error.
- Reglas de Firebase rechazan datos inválidos incluso si se intenta escribir por fuera de la app.

---

## 6. Estructura del proyecto

```
DirectorioEmpleados/
├── app/
│   ├── google-services.json            Configuración de Firebase
│   ├── build.gradle                    Dependencias (Firebase, Material, osmdroid, Maps)
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/uth/directorioempleados/
│       │   ├── data/
│       │   │   ├── Empleado.java              Modelo (id, nombre, cargo, latitud, longitud)
│       │   │   └── EmpleadoRepository.java    CRUD en Realtime Database + datos demo
│       │   ├── ui/
│       │   │   ├── LoginActivity.java         Autenticación y mensajes de error
│       │   │   ├── MainActivity.java          Lista, menú, eliminar
│       │   │   ├── EmpleadoAdapter.java       RecyclerView
│       │   │   ├── EmpleadoFormActivity.java  Crear/editar + validación
│       │   │   ├── MapaActivity.java          Mapa OpenStreetMap (osmdroid)
│       │   │   └── MapaGoogleActivity.java    Mapa Google Maps (variante)
│       │   └── util/
│       │       └── AuthErrorMessages.java     Traducción de errores de Firebase Auth
│       └── res/
│           ├── layout/                        activity_login, activity_main, item_empleado,
│           │                                  activity_empleado_form, activity_mapa, info_window…
│           ├── menu/menu_main.xml             Ver mapa · Datos de prueba · Cerrar sesión
│           └── values/                        strings.xml, colors.xml, themes.xml
├── firebase/
│   ├── database.rules.json             Reglas de seguridad + validación
│   └── empleados.json                  Datos de prueba
└── README.md
```

---

## 7. Solución de problemas

| Síntoma | Causa / solución |
|---|---|
| «Firebase no está configurado» | Falta `app/google-services.json` o el paquete no coincide (`com.uth.directorioempleados`). |
| `CONFIGURATION_NOT_FOUND` al iniciar sesión | No está habilitado el proveedor **Correo electrónico/Contraseña** en Authentication. |
| `INVALID_LOGIN_CREDENTIALS` | El usuario no existe en **Authentication → Users** o la contraseña es incorrecta. |
| `Permission denied` en la base | No hay sesión iniciada o las reglas no están publicadas. |
| Los cambios no aparecen | Verifica la conexión; la app escucha la base en tiempo real (`addValueEventListener`). |
| «The API key is invalid» / mapa en blanco (Google) | Falta habilitar *Maps SDK for Android* o la clave está mal restringida. |
| El mapa de OpenStreetMap sale gris | Falta conexión a internet (las teselas se descargan la primera vez). |
| No aparece el menú ⋮ | Usa el APK nuevo: **Run ▶** reinstala la app en el teléfono. |

---

## 8. Notas de seguridad

- El archivo `google-services.json` **no es un secreto**: contiene el ID del proyecto y la API
  Key de Firebase, que es pública por diseño. La seguridad real está en las **reglas** de la
  Realtime Database y en las reglas de **Firebase Authentication**.
- Nunca subas a GitHub: `local.properties`, keystores (`*.jks`, `*.keystore`) ni claves de
  Google Maps personales (si restringes la clave, GitHub la expone igual).
- El repositorio incluye `.gitignore` para excluir carpetas de compilación, `.gradle`, `.idea`
  y `local.properties`.
