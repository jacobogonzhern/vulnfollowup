# C06 y C07 — Listado, filtros y detalle Android

Responsable: Lucas López. Preparación con asistencia de Codex/ChatGPT, 17/11/2026.

## C06: listado (semana 4)

He conectado una pantalla de vulnerabilidades con un ViewModel y una interfaz de repositorio. El listado muestra identificador, título, severidad, CVSS, estado y responsable. Utiliza la paginación de A06 y diferencia carga, error y lista vacía. Los datos sin valoración o responsable se muestran como tales.

## C07: filtros y detalle (semana 5)

He añadido búsqueda por título o identificador, selección múltiple de severidad y estado, IDs opcionales de activo, proveedor y responsable, rango CVSS y orden. Los filtros se combinan con AND; las opciones de un mismo campo se combinan con OR. Aplicar o limpiar reinicia la paginación. Se rechazan IDs no positivos y rangos CVSS incorrectos.

Desde una fila se consulta su detalle por ID. Muestra descripción, activos, responsable, fechas, referencias y valoración CVSS si existe. Al volver se conserva el listado, sus filtros, página y posición de desplazamiento. Se cancelan las peticiones sustituidas y se ignoran respuestas anteriores.

## Conexión y demostración

El cliente Retrofit sigue `GET /api/vulnerabilities` y `GET /api/vulnerabilities/{id}` del contrato A06 fusionado mediante PR #41 (484ef4b). Envía los parámetros repetibles como `severity=...&severity=...` y obtiene el Bearer de la sesión C03 en memoria. No guarda tokens ni contraseñas en disco ni los registra.

El login conserva su funcionamiento real. En debug existe un botón separado «Probar Android con datos ficticios». La demostración muestra un aviso permanente y utiliza 27 registros VFU sintéticos. Permite recorrer Datos, Vacío, Error, 401, 403 y 404. Nunca se usa como sustitución automática de un error de la API. Release no muestra el acceso a la demostración.

La demostración no autentica contra el servidor ni prueba A09. En los fixtures, activo 1 se relaciona con proveedor 1 y activo 2 con proveedor 2; ese metadato no añade campos al JSON del contrato.

## Validación

Compilación `:app:assembleDebug` y `:app:testDebugUnitTest` ejecutadas desde Android Studio: 25 pruebas unitarias aprobadas, sin fallos ni errores. Doce corresponden a `VulnerabilityRepositoryTest`: filtros combinados, varios estados, proveedor inexistente, CVSS nulo, orden, paginación, página fuera de rango, validación, JSON A06, 27 fixtures y escenarios negativos.

`:app:lintDebug`: 0 errores y 17 avisos. Se adjuntan los XML de pruebas y lint. Las comprobaciones de consola anteriores no arrancaron por un problema de conexión con el daemon; la ejecución comprobada se realizó desde Android Studio.

`:app:connectedDebugAndroidTest`: 8 pruebas instrumentadas aprobadas en el emulador API 37, sin fallos ni errores. Cinco nuevas comprueban: apertura del detalle y regreso al listado; filtros sin resultados y limpieza; error de red y reintento; detalle 404 sin perder la lista; carga visible hasta que responde el repositorio. Las otras tres conservan las comprobaciones de C03 y el contexto de la aplicación. El XML está en `instrumentadas.xml`. Estas pruebas inyectan un repositorio de prueba y no conectan con A09.

## Pendiente de integración real

Revisar e integrar la base Android C01/C03 con el equipo. Cuando esté A09, comprobar las respuestas JSON, la autenticación, los filtros y la paginación contra el backend real. La configuración release sigue pendiente del despliegue del proyecto. No se incluyen cambios de estado ni asignación (C09).

## Uso de IA

He utilizado Codex/ChatGPT para implementar, revisar y comprobar el código y redactar la documentación. Debo comprenderlo y revisarlo antes de la defensa. Los datos y las pruebas simuladas no acreditan conexión al backend ni resultados de un piloto.
