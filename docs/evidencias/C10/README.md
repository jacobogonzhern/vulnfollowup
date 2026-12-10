# C10 · Peticiones por sesión sin caché («antes»)

El 10 de diciembre de 2026 medí **5 peticiones HTTP en una sesión** contra la API local de A09, con datos de prueba. Las cinco devolvieron HTTP 200. Cuatro fueron lecturas de vulnerabilidades y una fue el inicio de sesión.

## Recorrido

| Paso | Operación | Peticiones | Resultado |
| --- | --- | ---: | --- |
| 1 | Iniciar sesión con el rol ANALYST | 1 | Sesión iniciada |
| 2 | Cargar el listado sin filtros | 1 | 23 registros |
| 3 | Filtrar por el identificador de un registro del listado | 1 | 1 registro |
| 4 | Abrir el detalle del registro | 1 | Detalle del ID 2 |
| 5 | Volver al listado conservado en memoria de pantalla | 0 | Sin recarga del listado |
| 6 | Volver a abrir el mismo detalle | 1 | El servidor volvió a recibir la petición |
| **Total** | | **5** | |

Ejecuté en la JVM las clases compiladas `ApiClient`, `RetrofitLoginRepository` y `RetrofitVulnerabilityRepository` de Android (`92a66d2`), con Retrofit 3.0.0 y el cliente OkHttp por defecto, sin caché HTTP configurada. La prueba reproduce en el cliente de red la secuencia de cargas de la sesión. El paso de volver se representa sin llamada porque `back()` conserva la lista que ya se muestra. El emulador falló al iniciar, así que esta medición cubre el cliente de red y la API real. La interfaz quedó fuera de esta ejecución.

## Evidencia

Conté las solicitudes en el registro de acceso de Tomcat. El registro recoge método, ruta y código HTTP. El listado inicial y el filtrado tienen la misma ruta y difieren en los parámetros enviados por el cliente.

```text
POST /api/auth/login 200
GET /api/vulnerabilities 200
GET /api/vulnerabilities 200
GET /api/vulnerabilities/2 200
GET /api/vulnerabilities/2 200
```

Para comparar el resultado «después», repetiré desde un inicio de sesión nuevo el mismo recorrido y mediré las solicitudes que reciban el servidor con el mismo conjunto de datos y los mismos pasos.
