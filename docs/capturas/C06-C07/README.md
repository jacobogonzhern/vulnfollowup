# Capturas de C06 y C07

Capturas reales del emulador Android, tomadas el 17/11/2026. Todas muestran el modo de demostración identificado en pantalla; no prueban una conexión real con A09.

| Archivo | Evidencia |
| --- | --- |
| C06-C07_1.png | Listado inicial de 27 vulnerabilidades ficticias |
| C06-C07_2.png | Detalle de VFU-0004 |
| C06-C07_3.png | C06 · Segunda página del listado |
| C06-C07_4.png | C06 · Listado sin resultados |
| C06-C07_5.png | C06 · Error de conexión y reintento |
| C06-C07_6.png | C07 · Sesión caducada (401 simulado) |
| C06-C07_7.png | C07 · Acceso denegado (403 simulado) |
| C06-C07_8.png | C07 · Recurso no encontrado (404 simulado) |
| C06-C07_9.png | C07 · Selección de filtros |
| C06-C07_10.png | C07 · Resultado de los filtros |

## C06 · Segunda página del listado

He pulsado Siguiente y el contador pasa a Página 2 de 2, manteniendo 27 resultados. Anterior está disponible y Siguiente queda desactivado al llegar al final.

![C06 · Segunda página del listado](C06-C07_3.png)

## C06 · Listado sin resultados

He elegido el escenario Vacío y he limpiado los filtros. Se muestran 0 resultados, Página 1 de 1 y un mensaje que indica que no hay vulnerabilidades para esos filtros.

![C06 · Listado sin resultados](C06-C07_4.png)

## C06 · Error de conexión y reintento

He elegido el escenario Error. La app informa de que no se han podido cargar los datos y muestra Reintentar. Se comprueba el tratamiento visual del error sin confundirlo con una lista vacía.

![C06 · Error de conexión y reintento](C06-C07_5.png)

## C07 · Sesión caducada (401 simulado)

He elegido el escenario 401. La app muestra que la sesión ha caducado y pide volver a iniciar sesión. Esta captura comprueba el mensaje del cliente; no representa una autenticación real contra A09.

![C07 · Sesión caducada (401 simulado)](C06-C07_6.png)

## C07 · Acceso denegado (403 simulado)

He elegido el escenario 403 para comprobar que se informa de la falta de permisos. La aplicación muestra un aviso específico y ofrece reintentar, sin enseñar datos de demostración como respuesta de una consulta real.

![C07 · Acceso denegado (403 simulado)](C06-C07_7.png)

## C07 · Recurso no encontrado (404 simulado)

He elegido el escenario 404 en la consulta del listado. Se muestra el mensaje de recurso no encontrado y el botón Reintentar. No es una captura de detalle 404 ni una respuesta de A09.

![C07 · Recurso no encontrado (404 simulado)](C06-C07_8.png)

## C07 · Selección de filtros

He seleccionado severidad CRÍTICA y estado ABIERTA. Las opciones quedan marcadas antes de pulsar Aplicar; el listado de fondo todavía conserva los 27 resultados anteriores.

![C07 · Selección de filtros](C06-C07_9.png)

## C07 · Resultado de los filtros

Después de aplicar CRÍTICA y ABIERTA, aparecen solo dos coincidencias: VFU-0004 y VFU-0024. La página vuelve a 1 y los botones de paginación quedan desactivados porque solo hay una página.

![C07 · Resultado de los filtros](C06-C07_10.png)


