# Declaración de uso de inteligencia artificial

## Actualización C06/C07 — 17/11/2026

He utilizado OpenAI Codex/ChatGPT para preparar listado, filtros, detalle, repositorios, pruebas y documentación Android. Codex ejecutó desde Android Studio la compilación, las 25 pruebas unitarias (12 nuevas), 8 instrumentadas (5 nuevas) y lint (0 errores, 17 avisos). Los datos de demostración son sintéticos. La conexión real con A09 y la revisión humana siguen pendientes. Los resultados se recogen en docs/evidencias/C06-C07/; no atribuyo al alumno comprobaciones realizadas por la herramienta.

Registro de cada uso de herramientas de IA durante el proyecto: qué herramienta, para qué y qué revisamos o corregimos nosotros.

| Fecha | Herramienta | Para qué la usamos | Qué revisamos o corregimos |
|---|---|---|---|
| 2026-10-20 | Claude (Anthropic) | Plan de trabajo del proyecto y creación de la estructura inicial del repositorio (carpetas, .gitignore, plantillas de README, decisiones y esta declaración) | Revisión de la estructura frente al apartado 12.3 del enunciado |
| 2026-10-25 | OpenAI Codex / ChatGPT | Implementación asistida del esqueleto Android C01: navegación, ViewModel, Retrofit, pruebas, comentarios en primera persona, documentación y preparación de la integración Git | Codex ejecutó compilación, instalación, navegación manual, 3 pruebas unitarias, 2 instrumentadas y lint en Android Studio. Corrigió la incompatibilidad de Espresso y documentó 18 avisos de lint. La revisión humana del código, su comprensión para la defensa y la revisión de la PR por un compañero siguen pendientes; no atribuyo al alumno verificaciones que ejecutó la herramienta. |
| 2026-11-04 | OpenAI Codex / ChatGPT | Implementación, comentarios, pruebas y documentación del login Android C03 | Codex ejecutó compilación, 13 unitarias, 3 instrumentadas y lint (0 errores, 19 avisos); corrigió dos errores lint y la integración de navegación detectada por las pruebas. Capturas con red simulada. A05, API 26, dispositivo físico y revisión humana pendientes. |
