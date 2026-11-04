# Registro de decisiones técnicas

Cada decisión importante del proyecto, con las alternativas que descartamos y por qué. Este registro alimenta el apartado de justificación técnica de la memoria.

| Fecha | Decisión | Alternativas descartadas | Por qué |
|---|---|---|---|
| 2026-10-20 | Un único repositorio con la estructura recomendada en el apartado 12.3 del enunciado | Un repositorio por cada pieza (backend, web, Android) | Lo recomienda el enunciado, facilita la entrega en todos los módulos y mantiene juntos código y documentación |
| 2026-10-20 | La rama `main` protegida: todo entra mediante pull request revisada por otro miembro | Subir directamente a `main` | Evita romper el proyecto y obliga a que cada miembro conozca el trabajo de los demás |
| 2026-10-24 | PostgreSQL 17 en un contenedor con Docker Compose | Instalar PostgreSQL a mano en cada ordenador | Los tres tenemos la misma versión y la misma configuración, y se arranca con un solo comando |
| 2026-10-24 | Configuración en variables de entorno: `.env` fuera de Git y `.env.example` como plantilla | Escribir usuario y contraseña en `application.yml` | El enunciado prohíbe contraseñas reales en la configuración; cada miembro usa la suya |
| 2026-10-24 | Flyway crea las tablas y Hibernate solo las valida (`ddl-auto: validate`) | `ddl-auto: update` | Los cambios del esquema quedan versionados en SQL y son reproducibles; `update` no borra ni renombra y puede dejar la base de datos inconsistente |
| 2026-10-24 | Java 21 como versión del proyecto | Java 25 | Las dos son LTS, pero el 21 es más probable que lo tengan el equipo y el profesorado; un JDK 25 compila sin problema para 21 |
| 2026-10-24 | Maven 3.9.11 en el Maven Wrapper | Maven 3.10.0, el que puso Spring Initializr | IntelliJ no sincronizaba el proyecto con 3.10.0 (error de Guice); con 3.9.11 funciona y no cambia nada al compilar |
| 2026-10-24 | Spring Boot Actuator exponiendo solo `health` e `info` | No tener endpoint de estado, o exponer todos los de Actuator | La demostración final pide comprobar el estado del servicio; exponer todos sería un riesgo de seguridad |
| 2026-10-24 | Roles en una tabla `role` con clave ajena desde `app_user` | Guardar el rol como texto en `app_user` | Normaliza el modelo y permite añadir roles sin tocar la tabla de usuarios |
| 2026-10-24 | Tabla `app_user` en vez de `user` | Llamarla `user` | `user` es una palabra reservada en PostgreSQL y daría errores |
| 2026-10-24 | Relación N:M vulnerabilidad–activo con la tabla intermedia `vulnerability_asset` | Una columna `asset_id` en `vulnerability` | Una misma vulnerabilidad puede afectar a varios activos, y el enunciado exige la relación N:M |
| 2026-10-24 | Valoraciones CVSS en una tabla aparte (`cvss_assessment`) con `is_current` | Guardar vector y puntuación dentro de `vulnerability` | Conserva el historial de valoraciones; solo una puede estar vigente |
| 2026-10-24 | Guardar `severity` aunque se deduce de `base_score`, con un CHECK que obliga a que cuadren | No guardarla y calcularla siempre | Rompe la 3FN a propósito (dependencia transitiva), pero lo pide el enunciado y acelera los filtros; el CHECK impide incoherencias |
| 2026-10-24 | Referencias de cada vulnerabilidad en `vulnerability_reference` | Todas las URL en un texto separadas por comas | Un campo con varios valores rompe la 1FN y no se puede consultar bien |
| 2026-10-24 | Columna `version` en `vulnerability` para bloqueo optimista | Bloqueo pesimista o `synchronized` | Evita que dos analistas se pisen sin bloquear la tabla, y funciona aunque haya varias instancias del backend |
| 2026-10-24 | Los activos y usuarios se desactivan, no se borran | Borrado físico | Se conserva el historial de vulnerabilidades y la auditoría |
| 2026-11-04 | C05: BPMN documental con pool, tres carriles y decisión exclusiva; regla de riesgo tomada de A06 | Flujograma genérico; motor de procesos; ampliar permisos de ANALYST | Distingo responsabilidades, conservo fuente editable y no adelanto A12. Revisión semántica del equipo pendiente. |
