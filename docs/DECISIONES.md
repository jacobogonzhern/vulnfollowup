# Registro de decisiones técnicas

## C06 y C07 — 17/11/2026

He separado el repositorio de vulnerabilidades, el estado en ViewModel y las pantallas. Utilizo los endpoints y parámetros de A06; no implemento el backend A09 ni amplío el contrato. La demostración debug tiene acceso y aviso propios: un fallo de la API real nunca activa datos ficticios. La lista conserva filtros, página y desplazamiento al volver del detalle. Las solicitudes sustituidas se cancelan y sus respuestas antiguas se descartan. La validación de IDs y CVSS evita enviar filtros incorrectos.

La entrega se apoya en C03 y debe revisarse junto a esa dependencia. Los tests de datos simulados y la compilación Android no sustituyen la prueba de integración real con A09. No adelanto los cambios de estado o responsable de C09.

Cada decisión importante del proyecto, con las alternativas que descartamos y por qué. Este registro alimenta el apartado de justificación técnica de la memoria.

| Fecha | Decisión | Alternativas descartadas | Por qué |
|---|---|---|---|
| 2026-10-20 | Un único repositorio con la estructura recomendada en el apartado 12.3 del enunciado | Un repositorio por cada pieza (backend, web, Android) | Lo recomienda el enunciado, facilita la entrega en todos los módulos y mantiene juntos código y documentación |
| 2026-10-20 | La rama `main` protegida: todo entra mediante pull request revisada por otro miembro | Subir directamente a `main` | Evita romper el proyecto y obliga a que cada miembro conozca el trabajo de los demás |
| 2026-10-25 | C01: conservar Kotlin, Compose y Material 3; usar Navigation Compose 2.9.5 | Cambiar a XML/Fragments; gestionar la pila manualmente | Respeto el proyecto creado y uso la pila de Jetpack para demostrar Inicio/Acerca de/retorno sin adelantar C03. |
| 2026-10-25 | C01: ViewModel de Activity con StateFlow de solo lectura | Estado solo en composables; LiveData | Separo el estado de presentación y lo comparto entre destinos respetando el ciclo de vida. |
| 2026-10-25 | C01: Retrofit 3.0.0 con Gson y servicio sin endpoints hasta A06 | Inventar login o health; consumir una API externa de ejemplo | Retrofit es requisito de C01; preparo el cliente sin imponer un contrato al backend. Uso un dominio reservado .invalid y no envío peticiones al arrancar. |
| 2026-10-25 | C01: actualizar Espresso a 3.7.0 y AndroidX JUnit a 1.3.0 | Mantener Espresso 3.5.1; quitar comprobaciones del test | La prueba falló por InputManager.getInstance en el emulador API 37; con herramientas estables actualizadas pasó la misma prueba. Conservo el fallo inicial y el resultado final. |
| 2026-11-04 | C03: AuthApi según A06, repositorio inyectable y token solo en memoria del ViewModel; HTTP debug limitado a 10.0.2.2 | Petición en composables; credenciales persistentes; HTTP global | Separo UI y red, pruebo sin A05 y evito guardar secretos. C01 y A06 son dependencias pendientes de fusión. |
