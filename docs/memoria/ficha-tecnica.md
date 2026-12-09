# Ficha técnica del backend

Resumen para la memoria del proyecto: tecnologías con sus versiones, arquitectura por capas, concurrencia y seguridad. Las decisiones y sus alternativas descartadas están en [`../DECISIONES.md`](../DECISIONES.md).

## 1. Stack tecnológico

| Pieza | Tecnología | Versión | Para qué se usa |
|---|---|---|---|
| Lenguaje | Java | 21 (LTS; compila también con JDK 25) | Todo el backend |
| Framework | Spring Boot | 4.1.2 | Servidor web, configuración y arranque |
| Servidor web | Tomcat embebido | 11.0.x (el que trae Spring Boot) | Atiende las peticiones HTTPS |
| API REST | Spring Web MVC | 7.0.x (Spring Framework) | Controladores `@RestController` |
| Acceso a datos | Spring Data JPA + Hibernate | 4.1.x / 7.4.x | Repositorios y entidades (casi todo el acceso a datos) |
| Acceso a datos (JDBC) | `JdbcTemplate` (Spring JDBC) | 7.0.x | `DashboardDao`: recuentos del dashboard |
| Pool de conexiones | HikariCP | 7.0.x | Conexiones a la base de datos |
| Base de datos | PostgreSQL | 17 (Docker Compose) | Datos de la aplicación |
| Migraciones | Flyway | 12.4.0 | Crea y versiona el esquema (`ddl-auto: validate`) |
| Seguridad | Spring Security | 7.1.x | Filtros, roles y `@PreAuthorize` |
| Tokens | jjwt | 0.12.6 | Firma y lectura de los JWT |
| Contraseñas | BCrypt (Spring Security) | — | Hash de las contraseñas |
| Validación | Jakarta Bean Validation | (la de Spring Boot) | Validación de las peticiones |
| JSON | Jackson | 3.1.x (`tools.jackson`) | Lectura y escritura de JSON |
| Documentación | springdoc-openapi + contrato `docs/api/openapi.yaml` | 3.2.0 | Swagger UI |
| Pruebas | JUnit + Mockito + Spring Test (MockMvc) | JUnit 6.0.x, Mockito 5.23 | 168 tests |
| Construcción | Maven (Maven Wrapper) | 3.9.11 | `./mvnw` |
| Cifrado del transporte | TLS con certificado autofirmado (`keytool`, PKCS12) | — | HTTPS en el puerto 8443 |

> Las versiones de las librerías de Spring las fija el BOM de Spring Boot 4.1.2; son las que resuelve Maven en este proyecto. Las que no se fijan en el `pom.xml` (jjwt y springdoc sí se fijan) conviene revisarlas con `./mvnw dependency:tree` antes de la entrega.

## 2. Arquitectura y capas

Aplicación monolítica en capas. Cada capa solo habla con la de debajo:

```
Cliente (web, Android, Postman)
        │  HTTPS + JSON + cabecera Authorization: Bearer <JWT>
        ▼
security/      JwtAuthenticationFilter → identifica al usuario y su rol
        ▼
controller/    @RestController: recibe la petición, valida, comprueba el rol (@PreAuthorize) y devuelve un DTO
        ▼
service/       Reglas de negocio y transacciones (@Transactional): estados, prioridad, regla DORA, importación
        ▼
repository/    Spring Data JPA (entidades)  ·  DashboardDao (JDBC con JdbcTemplate)
        ▼
PostgreSQL 17  (esquema creado por Flyway)
```

| Paquete | Contenido |
|---|---|
| `controller` | Endpoints REST y `ApiExceptionHandler` (todos los errores salen con el formato `ErrorResponse`) |
| `service` | Lógica de negocio: `VulnerabilityService`, `AssetService`, `ProviderService`, `ImportService`, `DashboardService`, `PriorityCalculator`… |
| `repository` | Repositorios JPA, especificaciones para los filtros combinados y `DashboardDao` (JDBC) |
| `domain` | Entidades JPA y enumeraciones (`Vulnerability`, `Asset`, `IctProvider`, `Severity`…) |
| `dto` | Objetos de entrada y salida de la API (nunca se devuelven entidades) |
| `security` | JWT, filtro de autenticación, configuración de Spring Security |
| `config` | OpenAPI, carga inicial (`SeedRunner`) y el `ExecutorService` de importaciones |
| `validation` / `exception` | Validador CVSS y excepciones de negocio |

Datos: 11 tablas (`app_user`, `role`, `asset`, `ict_provider`, `vulnerability`, `vulnerability_asset` N:M, `vulnerability_reference`, `cvss_assessment`, `remediation_comment`, `import_job`, `audit_log`), esquema en `database/schema.sql` y en `db/migration/V1__schema.sql`.

## 3. Concurrencia

| Mecanismo | Dónde | Qué resuelve |
|---|---|---|
| `ExecutorService` de hilos fijos (`ImportExecutorConfig`, `app.import.threads`) | `POST /api/imports` | La importación se procesa en segundo plano: la petición responde `202` al momento con el job `PENDIENTE` y el cliente consulta `GET /api/imports/{id}`. El pool fijo limita las importaciones simultáneas; el resto espera en cola |
| `AtomicInteger` (`ImportMetrics`) | `GET /api/imports/stats` | Contadores compartidos por todos los hilos del pool (en curso, completadas, fallidas, registros importados). No se pierde ninguna actualización y no hace falta bloquear. Lo demuestra `ImportMetricsConcurrencyTest` (32 hilos × 2.000 operaciones) |
| Transacciones (`@Transactional`) | `ImportPersister` | La importación guarda todas las vulnerabilidades o ninguna (rollback). El `import_job` se guarda en transacciones aparte para que sobreviva al rollback |
| Bloqueo optimista (`@Version`) | `vulnerability.version` | Si dos analistas editan a la vez la misma vulnerabilidad, el segundo recibe `409 Conflict` en vez de pisar el cambio |
| Índice único parcial `ux_cvss_current` | Base de datos | Solo puede haber una valoración CVSS vigente aunque lleguen dos peticiones a la vez |
| Orden de publicación del estado final | `ImportService.finish` | Las métricas y la auditoría se escriben **antes** de marcar el job `COMPLETADA`/`FALLIDA`, porque otro hilo (el cliente que consulta) puede leerlo en cualquier momento |

El pool se cierra con `shutdown()` al parar la aplicación (`destroyMethod`), de modo que las importaciones en curso terminan.

## 4. Seguridad

| Medida | Detalle |
|---|---|
| **HTTPS** | `server.ssl.*` en `application.yml`. Certificado autofirmado de desarrollo (RSA 2048, SAN `localhost`, 365 días) creado con `keytool` en un almacén PKCS12 (`backend/ssl/generar-certificado.ps1`). La contraseña del almacén está en `.env` (`SSL_KEYSTORE_PASSWORD`) y el `.p12` no se sube a Git. En producción se usaría un certificado de una CA |
| **Autenticación** | Login con usuario y contraseña → JWT firmado (HS256) con caducidad de 1 hora. Se envía en `Authorization: Bearer`. Sin sesión en el servidor (`STATELESS`), por eso no hace falta CSRF |
| **Contraseñas** | BCrypt (hash lento con sal). Mismo mensaje de error si falla el usuario o la contraseña |
| **Roles** | `ADMIN` (todo, incluidos proveedores e importaciones), `ANALYST` (lee, crea y edita activos y vulnerabilidades), `VIEWER` (solo lectura). Se comprueban con `@PreAuthorize` en cada controlador. `401` sin token válido y `403` con rol insuficiente, con el formato `ErrorResponse` |
| **Usuarios al día** | El filtro carga el usuario de la base de datos en cada petición: un usuario desactivado o con otro rol pierde el acceso al momento |
| **Secretos fuera del código** | `JWT_SECRET` (mínimo 32 caracteres, el backend no arranca con menos), contraseña de la base de datos y del certificado en `.env`, que está en `.gitignore`; `.env.example` es la plantilla |
| **Entrada** | Bean Validation en las peticiones, validador CVSS propio, consultas con parámetros (sin SQL concatenado con datos del usuario) y tope de 5 MB en los ficheros subidos |
| **Auditoría** | Tabla `audit_log`: cada importación (usuario, fichero, resultado y número de registros) queda registrada |
