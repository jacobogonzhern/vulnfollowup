# Mediciones de sostenibilidad

Medimos el consumo de `GET /api/vulnerabilities` **antes** (A11) y **después** (A17) de aplicar dos buenas prácticas de software sostenible: **paginación de resultados** y **compresión de las respuestas (gzip)**. Menos datos por la red y menos consultas significan menos energía en el servidor, en la red y en el dispositivo del usuario.

> **Estado:** la columna «Después» está vacía a propósito. Se rellena en la A17 con **exactamente el mismo método** que se describe abajo.

## Resultados

| Métrica | Antes (A11) | Después (A17) |
|---|---|---|
| Tamaño de la respuesta, **lista completa de 500 vulnerabilidades** (5 peticiones de `size=100`, sin gzip) | **140,9 KB** | |
| Tiempo de respuesta, la misma lista completa (media de 5 mediciones) | **113,6 ms** (112, 115, 102, 98, 142) | |
| Consultas SQL, la misma lista completa | **30** (6 por petición) | |
| Tamaño de **una** petición `size=100` (sin gzip) | **28,4 KB** | |
| Tiempo de **una** petición `size=100` (media de 5) | **23,1 ms** (17, 21, 17, 43, 17) | |
| Consultas SQL de **una** petición `size=100` | **6** | |
| Referencia: una página de 25 (`size=25`, sin gzip) | 7,2 KB · 16,3 ms · 5 consultas | |
| Comprobación de que el gzip está desactivado: lista completa con `--compressed` | 140,9 KB (igual que sin comprimir) | |

Captura del terminal con la salida completa: [`captura-antes.txt`](captura-antes.txt).

### Cómo leer los números

- **«Lista completa» = 5 peticiones de `size=100`.** El contrato de la API limita `size` a 100 (`size=500` devuelve `400` con «El tamaño de página debe estar entre 1 y 100»), así que lo máximo que la API deja pedir de una vez es 100 registros. Para medir «sin paginación efectiva» se descargan las 500 vulnerabilidades pidiendo cinco páginas de 100, que es lo que tendría que hacer un cliente que quiera la lista entera. El script suma tamaño, tiempo y consultas de las cinco peticiones.
- La respuesta de la lista son **resúmenes** (id, identificador, título, estado, puntuación, responsable, activos…), unos 290 bytes por fila. Por eso las cifras son menores que las del ejemplo del enunciado (180 KB con 500 registros): la proporción es parecida (140,9 KB las 500 filas frente a 7,2 KB las 25).
- **El número de consultas no crece con las filas.** Una petición hace 6 consultas con 100 filas y 5 con 25, no 100 + 1: el listado de la A09 evita el problema N+1 (`join fetch` del responsable, `default_batch_fetch_size` para los activos y una sola consulta para las valoraciones). Una de las consultas es la del usuario que hace el filtro JWT en cada petición. Lo que sí baja con la paginación es el número de peticiones y los bytes transferidos.
- El tiempo es el de ir a `localhost`; en una red real el tamaño pesa mucho más.

## Método (reproducible)

**Herramienta única: `curl.exe`** (viene con Windows 10/11), siempre a través del script [`medir.ps1`](medir.ps1), que ejecuta por cada petición:

```powershell
curl.exe -s -o NUL -w "%{http_code} %{size_download} %{time_total}" [--compressed] -H "Authorization: Bearer <token>" "http://localhost:8081/api/vulnerabilities?page=<n>&size=<size>"
```

- `size_download` son los bytes que viajan por la red (si hay gzip, ya comprimidos).
- `--compressed` envía `Accept-Encoding: gzip`. **Sin esa opción el servidor nunca comprime.** Ahora mismo no comprime aunque se pida (`server.compression.enabled` está desactivado, que es el valor por defecto de Spring Boot).
- Se hace una petición de **calentamiento que no cuenta** (la primera carga clases y abre conexiones) y después **5 mediciones**; se anota la media.
- Las consultas SQL se cuentan activando el log de Hibernate (`org.hibernate.SQL`, nivel DEBUG) y contando sus líneas durante las mediciones.

### Pasos

Desde la raíz del repositorio, con la base de datos arrancada (`docker compose up -d`):

1. **Arrancar el backend en el puerto 8081 con el log SQL** (desde `backend/`; así no se toca el servidor normal):

   ```powershell
   ./mvnw spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --logging.level.org.hibernate.SQL=DEBUG --logging.file.name=medicion.log"
   ```

   > La variable de entorno `LOGGING_LEVEL_ORG_HIBERNATE_SQL` **no sirve**: Spring pasa el nombre a minúsculas y el logger se llama `org.hibernate.SQL`.

2. **Generar e importar 500 vulnerabilidades sintéticas** (identificadores `SYN-0001`…; necesitan activos: si la base de datos está vacía, arranca antes con `APP_SEED=true`). La contraseña de `admin1` está en el README:

   ```powershell
   cd docs\sostenibilidad
   $env:VULN_ADMIN_PASSWORD = "<contraseña de admin1>"
   .\generar-datos.ps1 -BaseUrl http://localhost:8081
   ```

3. **Medir el «antes»** (contraseña de `analyst1` en el README):

   ```powershell
   $env:VULN_PASSWORD = "<contraseña de analyst1>"
   .\medir.ps1 -BaseUrl http://localhost:8081 -Size 100 -Pages 5 -LogFile ..\..\backend\medicion.log
   ```

4. **Borrar los datos sintéticos** al terminar (solo existen para medir):

   ```powershell
   .\generar-datos.ps1 -Limpiar
   ```

### Comandos exactos para el «después» (A17)

Con las mismas 500 vulnerabilidades y el mismo equipo:

```powershell
# Una página de 25 con gzip: lo que descarga ahora el cliente
.\medir.ps1 -BaseUrl http://localhost:8081 -Size 25 -Gzip -LogFile ..\..\backend\medicion.log

# La lista completa con las mismas 5 peticiones de 100, ahora con gzip (aísla el efecto de la compresión)
.\medir.ps1 -BaseUrl http://localhost:8081 -Size 100 -Pages 5 -Gzip -LogFile ..\..\backend\medicion.log
```

Para activar la compresión en la A17: `server.compression.enabled=true` (y `mime-types` para `application/json`, `min-response-size`) en `application.yml`. Comparar la fila «lista completa» del antes con estas dos mediciones.

## Condiciones de la medición del «antes»

| Dato | Valor |
|---|---|
| Fecha | 2026-11-23 |
| Equipo | Intel Core i7-1255U (12 hilos), 31,7 GB de RAM, Windows 11 Home |
| Software | Java 25, Spring Boot 4.1.2, PostgreSQL 17 en Docker (local, puerto 5433) |
| Datos | 501 vulnerabilidades en la tabla: 500 sintéticas (`SYN-0001`…`SYN-0500`, generadas por `generar-datos.ps1`) más 1 que ya existía. Cada una con 1–2 activos, una valoración CVSS vigente y 2 referencias. |
| Red | `localhost` (sin latencia de red real) |
| Compresión | Desactivada (`server.compression.enabled=false`, valor por defecto) |
| Paginación | La máxima que permite la API: `size=100`. Orden por defecto: `baseScore,desc` |
| Aplicación | Rama `feature/A10-importador-json` sin cambios de rendimiento |
| Repeticiones | 1 de calentamiento (descartada) + 5 mediciones; se anota la media |

Los tiempos varían unos milisegundos entre ejecuciones; lo importante al comparar es el orden de magnitud y la proporción, y repetir el «después» en el mismo equipo y con la misma carga.
