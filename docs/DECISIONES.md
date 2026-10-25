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
