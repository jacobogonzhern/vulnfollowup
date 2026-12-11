# C03 — Android login

## Run

Open `android-app/` in Android Studio. Keep the SDK and JDK requirements recorded in the historical C01 section below. Synchronise Gradle and run `app` on an emulator.

The DEBUG build calls `https://10.0.2.2:8443/api/auth/login`. `10.0.2.2` means the host computer from the Android emulator; `localhost` would mean the emulator itself. Start the backend over HTTPS (port `8443`) and install the exported development certificate (`vulnfollowup.cer`) as a user CA on the emulator (or, for local HTTP-only testing, start the backend with `SSL_ENABLED=false` and `SERVER_PORT=8080` and adjust `API_BASE_URL` / `network_security_config.xml`). No real credentials are included here.

In debug, `network_security_config.xml` trusts system and user-installed certificates for `10.0.2.2` over HTTPS (cleartext HTTP is disabled). RELEASE keeps HTTPS and an intentionally unconfigured `.invalid` URL. A physical device needs an agreed reachable HTTPS endpoint; this delivery has not configured one.

## Contract and dependencies

I follow LoginRequest and LoginResponse in A06 commit `f0511d79d05082c250e01f6df9537c53983655ac`: POST `/api/auth/login`, username/password, then token/tokenType/expiresIn/user. C01 and A06 were not merged into main when this branch was created. This branch is based on C01; review C01 first and rebase C03 after its merge. A06 changes or incomplete backend responses require agreement with the backend author.

The app opens on the login form. Successful authentication shows the existing empty Home screen, username and role, with About navigation and logout. This does not implement C06 lists or backend role enforcement.

## Session and error handling

I keep the token only in ViewModel memory and outside the UI state. There is no disk persistence, refresh token or automatic login after process death. Logout clears the session and cancels the outstanding call. I clear the password on success or failure and ignore late results after cancellation. I never log credentials or backend error bodies. A successful response must contain a nonempty token, Bearer tokenType, positive expiresIn and an active user with a supported role.

The form handles missing fields, username longer than 50 characters, loading, 401, connection failure, other HTTP failures and incomplete responses. Duplicate submission is disabled while loading. Passwords are masked and are sent unchanged; only the username is trimmed.

## Verification

```text
./gradlew testDebugUnitTest assembleDebug lintDebug
./gradlew connectedDebugAndroidTest
```

Unit tests use fake repository callbacks and fake Retrofit calls; the request test checks HTTP method, route and exact JSON fields. Instrumented tests simulate the network boundary to exercise validation, loading, credentials error, success, About navigation and logout. Simulated tests do not demonstrate interoperability with A05.

The actual execution status and limitations will be recorded in `../docs/evidencias/C03/` after verification. Do not treat the existence of a test as proof that it passed.

---

# Historical C01 documentation (scope and results before C03)

# VulnFollowUp · Android · C01

Esqueleto Android de la semana del 19 al 25 de octubre de 2026 (issue #26).

## Alcance

Kotlin, Jetpack Compose y Material 3. Navegación Inicio → Acerca de → Inicio, ViewModel compartido con StateFlow y cliente Retrofit con conversión JSON. Arranque sin servidor, datos de negocio ni credenciales.

No incluye login (C03), listado de vulnerabilidades (C06), filtros, cambios de estado ni Room. A06 debe definir el contrato antes de incorporar URL real, endpoints y DTOs. C02 (Lean Canvas) es una entrega distinta.

## Requisitos

- Android Studio con SDK Platform 37 y las herramientas que solicite Gradle.
- JDK 25 para el daemon, según `gradle/gradle-daemon-jvm.properties`; el código Java conserva destino 11.
- Internet para la primera descarga de Gradle y dependencias.
- Emulador o móvil API 26 o superior para pruebas de dispositivo.
- `local.properties` con la ruta local del SDK; no subir este archivo a Git.

Se conservan AGP 9.4.1, Gradle Wrapper 9.6.0 y el SDK 37 de la plantilla. Las versiones están fijadas en `gradle/libs.versions.toml` y el wrapper conserva su checksum.

## Abrir y ejecutar

1. Abrir esta carpeta en Android Studio y sincronizar Gradle.
2. Seleccionar el JDK de Gradle adecuado y aceptar las descargas necesarias.
3. Seleccionar un dispositivo y ejecutar `app`.
4. Comprobar Inicio, pulsar «Acerca de VulnFollowUp» y volver con el botón y con Atrás del sistema.

No hay usuarios de prueba: C01 no implementa autenticación.

## Comprobación reproducible en PowerShell

Desde esta carpeta, con Java disponible en JAVA_HOME o PATH:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

La segunda orden requiere un dispositivo conectado. También se incluye `verify-c01.ps1`:

```powershell
.\verify-c01.ps1
.\verify-c01.ps1 -RunDeviceTests
```

El script conserva logs y resúmenes de pruebas en `../docs/evidencias/C01`. Con un único dispositivo disponible ejecuta las pruebas instrumentadas y recupera las capturas creadas por el test. No modifica la política de ejecución de PowerShell. Si Windows impide ejecutar scripts, usar directamente las órdenes de Gradle anteriores.

APK debug desde el wrapper: `app/build/outputs/apk/debug/app-debug.apk`. Android Studio también puede generarlo en `app/build/intermediates/apk/debug/app-debug.apk`. Es un artefacto de prueba, no una publicación ni un APK de distribución firmado.

## Estructura

- `MainActivity.kt`: entrada y tema.
- `ui/VulnFollowUpApp.kt`: grafo y destinos Compose.
- `ui/AppViewModel.kt`: estado de UI observable, alcance Activity.
- `data/remote/ApiClient.kt`: Retrofit y servicio pendiente de A06.
- `res/values/strings.xml`: textos de interfaz.
- `src/test`: construcción de peticiones sin ejecutarlas y estado inicial.
- `src/androidTest`: arranque, navegación, recreación de Activity y retorno.
- `../docs/evidencias/C01/README.md`: decisiones, criterios y estado de validación.

## Estado real de la entrega

Validación realizada desde Android Studio el 25/10/2026: compilación correcta, instalación y arranque en Medium Phone API 37.0 (Android 17), navegación manual y cinco pruebas automáticas aprobadas (tres unitarias y dos instrumentadas). La última ejecución conjunta de tests y lint terminó con BUILD SUCCESSFUL en 46 segundos. Lint: cero errores y 18 avisos, principalmente de la plantilla y disponibilidad de versiones.

Los comentarios del código explican en primera persona las decisiones principales. Los informes, las capturas y el resumen se conservan en `../docs/evidencias/C01`.

El bloqueo de escritura de la terminal de Codex se resolvió ejecutando desde la interfaz de Android Studio. El primer arranque del emulador superó el timeout, pero terminó conectándose y el siguiente intento funcionó. Una prueba falló inicialmente por Espresso 3.5.1; actualizar a Espresso 3.7.0 y AndroidX JUnit 1.3.0 permitió superar la misma prueba sin eliminar sus comprobaciones.

La validación cubre API 37; todavía no se ha probado en un dispositivo API 26 ni en una máquina limpia. Esta entrega se prepara en `android-app/`, dentro de una rama exclusiva para C01. Las evidencias corresponden al proyecto original de Android Studio; los archivos de aplicación se conservan idénticos al incorporarlos. No se han cambiado archivos del backend o la web. Las capturas están en `../docs/capturas/C01/`.
