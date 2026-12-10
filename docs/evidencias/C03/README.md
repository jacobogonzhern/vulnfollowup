# C03 — Decisiones y evidencias (04/11/2026)

He implementado el login en Android usando el contrato A06 f0511d7. La rama parte de C01 e incorpora solamente su evolución Android: A01/A03 de main y los cambios de backend no se han copiado ni modificado.

He elegido un repositorio de autenticación inyectable y callbacks Retrofit frente a acoplar la petición al composable. El ViewModel expone StateFlow, impide envíos duplicados y descarta respuestas de intentos cancelados. El token queda solo en memoria y no entra en el estado de UI. No he añadido persistencia de sesión, Room ni listados.

He usado BuildConfig para separar la URL debug del destino release. Debug permite HTTP únicamente al host 10.0.2.2 del emulador; release mantiene HTTPS y un destino .invalid pendiente de configuración. No se ha desactivado la validación TLS. El backend debe comprobar los permisos; mostrar el rol no es autorización de servidor.

## Resultados ejecutados por Codex en Android Studio

- Compilación debug y APK: correcta.
- Unitarias: 13 aprobadas, 0 fallos y 0 errores (10 nuevas de login y 3 heredadas).
- Instrumentadas: 3 aprobadas, 0 fallos y 0 errores en Medium Phone API 37. Dos prueban la UI con red simulada; una verifica el contexto de la aplicación.
- Lint: 0 errores y 19 avisos, conservados en lint-debug.xml.
- Se repitieron los dos tests de UI mediante el runner para extraer capturas: OK (2 tests).

Las capturas de docs/capturas/C03/ son del emulador real con repositorio simulado: login, error y sesión. No muestran un acceso al backend A05. La sesión simulada no forma parte de la aplicación de producción: se inyecta solo desde los tests.

## Problemas y correcciones

La terminal no pudo configurar el proyecto y las comprobaciones se ejecutaron desde Android Studio. Lint detectó la creación de un ViewModel dentro del composable de prueba: la moví fuera. Las pruebas de UI detectaron que el formulario no estaba conectado con la navegación porque una sustitución de texto con acentos había fallado. Corregí explícitamente la integración y la codificación UTF-8; mantuve las mismas comprobaciones y pasaron. El informe instrumentado fallido está en fallo-inicial/.

## Límites y revisión pendiente

No he probado el login contra A05 ni un dispositivo físico o API 26. C01 y A06 siguen pendientes de fusión según la copia remota revisada hoy. C03 necesita revisión humana y un PR dependiente de C01; no debe fusionarse a main antes de resolver esa dependencia. Antes de la defensa debo comprender el código y repetir con el equipo la conexión real. No he realizado T04 ni redactado un acta ficticia.

Referencia de contrato: rama origin/feature/A06-contrato-api, commit f0511d79d05082c250e01f6df9537c53983655ac, docs/api/openapi.yaml.
