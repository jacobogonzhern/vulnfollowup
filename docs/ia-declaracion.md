# Declaración de uso de inteligencia artificial

Registro de cada uso de herramientas de IA durante el proyecto: qué herramienta, para qué y qué revisamos o corregimos nosotros.

| Fecha | Herramienta | Para qué la usamos | Qué revisamos o corregimos |
|---|---|---|---|
| 2026-10-20 | Asistente de IA | Plan de trabajo del proyecto y creación de la estructura inicial del repositorio (carpetas, .gitignore, plantillas de README, decisiones y esta declaración) | Revisión de la estructura frente al apartado 12.3 del enunciado |
| 2026-10-24 | Asistente de IA | Guía paso a paso del esqueleto del backend (A02); descompresión del proyecto de Spring Initializr, cambio de versión de Maven en el wrapper, creación del `.env` y redacción del README y de las decisiones | La configuración de `docker-compose.yml` y `application.yml` la hizo el equipo siguiendo la guía, y comprobó el arranque con `/actuator/health` |
| 2026-10-24 | Asistente de IA | Propuesta del modelo de datos (código DBML), generación del diagrama E-R en PNG y redacción de las decisiones del modelo | Revisión de cada tabla y relación frente al enunciado (apartados 4, 5, 6 y 11) y comprobación de las formas normales |
| 2026-10-29 | Asistente de IA | Propuesta del script `V1__schema.sql` a partir del diagrama E-R (A03) | El equipo lo revisó tabla a tabla, lo ejecutó con Flyway y comprobó las tablas en pgAdmin |
| 2026-11-02 | Asistente de IA | Redacción del contrato `openapi.yaml`, configuración de springdoc y corrección del paquete de `OpenApiConfig` (A06) | El equipo revisó los endpoints frente al apartado 8 del enunciado y los probó en Swagger UI |
| 2026-11-11 | Asistente de IA | Guía y código base de `CvssValidator` y sus tests JUnit (A08) | El equipo revisó las reglas frente al apartado 3 del enunciado, movió el test a `src/test/java` y ejecutó `./mvnw test` |
| 2026-11-11 | Asistente de IA | Código del CRUD de activos (A07): controlador, servicio, DTOs, filtros, manejo de errores y tests de integración | El equipo revisó cada regla frente al apartado 4 y al contrato A06, ejecutó `./mvnw test` con la base de datos arrancada y comprobó los endpoints en Swagger UI |
| 2026-11-17 | Asistente de IA | Código de la primera parte de A09 (alta, detalle, edición, activos N:M y valoraciones CVSS de vulnerabilidades) y sus tests de integración | El equipo revisó cada regla frente al apartado 4 y al contrato A06, ejecutó `./mvnw test` con la base de datos arrancada y comprobó los endpoints en Swagger UI |
| 2026-11-17 | Asistente de IA | Código de la segunda parte de A09 (cambio de estado con comentario, asignación, comentarios y listado con filtros combinados mediante JPA Specifications) y sus tests de integración | El equipo revisó el ciclo de estados y las consultas frente al apartado 4 y al contrato A06, ejecutó `./mvnw test` con la base de datos arrancada y comprobó los endpoints en Swagger UI |
