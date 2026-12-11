# Acta de seguimiento · Hito del 60 %

**Proyecto:** VulnFollowUp · 2.º DAM · Curso 2026-2027
**Fecha:** 10/12/2026
**Asistentes:** Jacobo González (backend), Alejandro Hevia (web y UI/UX), Lucas López (Android y documentación)

## 1. Estado de las tareas

| Bloque | Responsable | Hecho y fusionado en main |
|---|---|---|
| A · Backend | Jacobo González | A01–A14: modelo de datos, Flyway, entidades, seguridad JWT/BCrypt/roles, contrato OpenAPI, activos, validador CVSS, vulnerabilidades, importación JSON con rollback, medición de sostenibilidad, proveedores con regla DORA y dashboard, HTTPS, ExecutorService, contadores atómicos, DAO JDBC, schema.sql/data.sql y Postman |
| B · Web | Alejandro Hevia | B01 wireframes y guía de estilo; B03–B09 web completa (login, activos, listado con filtros, alta, detalle y remediación, dashboard y vista VIEWER, proveedores), integrada en el PR #74 |
| C · Android y documentación | Lucas López | C01–C07 (esqueleto, login, listado, filtros y detalle), C02 Lean Canvas, C04 datos de prueba, C05 BPMN, C08 DAFO, C10 medición sin caché, C11 prueba contra el backend real |

## 2. Problemas detectados

- Retraso de una semana al principio del proyecto, recuperado en las semanas 4 y 5.
- Conflictos al fusionar ramas encadenadas (A09–A14) y PR que estuvieron abiertos mucho tiempo.
- La web y Android se probaron primero con datos simulados hasta tener los endpoints reales.

## 3. Acuerdos para la entrega del hito (11/12/2026)

- Cerrar la integración en `main` (backend HTTPS, Postman, web y documentación) y revisar el PDF de la memoria antes del cierre.
- Probar el repositorio con un `git clone` limpio siguiendo el README (backend, Postman y web).
- Cada miembro entrega su zip `DAM2_vulnfollowup_vdic_…`.
