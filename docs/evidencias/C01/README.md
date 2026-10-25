# C01 · Decisiones técnicas y evidencias

Fecha: 25/10/2026. Responsable: C (Android). Referencia: issue #26, captura proporcionada por el usuario.

## Requisito y límites

«Proyecto Android con navegación, Retrofit y ViewModel. Compila y arranca vacía.»

El mapa de tareas sitúa C01 y C02 en S1, sin dependencias de entrada. C01 desbloquea C03. C03 también necesita A06 (contrato de API, S2). La infraestructura Android puede prepararse ya; no se define ningún endpoint del equipo. La segunda pantalla solo permite demostrar navegación y no anticipa una funcionalidad de negocio.

## Objetivos comprobables

| Objetivo | Comprobación | Estado |
|---|---|---|
| Generar APK debug con el wrapper | `:app:assembleDebug` termina con BUILD SUCCESSFUL | Superado desde Android Studio; BUILD SUCCESSFUL |
| Arrancar sin backend | Inicio visible sin configurar servidor | Superado en Medium Phone API 37.0 |
| Navegar y volver | Prueba instrumentada: Inicio → Acerca de → Inicio; Atrás del sistema | Superada en la última ejecución |
| Restaurar destino tras recreación | Recrear Activity en Acerca de y conservar ese destino | Superada en la última ejecución |
| Integrar Retrofit sin inventar API | Construir petición de prueba, verificar URL/método y `isExecuted == false` | Superada en la última ejecución |
| Exponer estado desde ViewModel | StateFlow de solo lectura observado con ciclo de vida | Inspección y prueba del estado inicial superadas |
| Calidad estática | `:app:lintDebug` | Superado: 0 errores; 18 avisos |

No se prometen tiempos de respuesta ni cifras de rendimiento que no se hayan medido.

## Decisiones y alternativas

| Decisión | Alternativas consideradas | Motivo y límite |
|---|---|---|
| Mantener Kotlin + Compose + Material 3 | XML/Fragments, cambiar de framework | Respeta el proyecto existente y evita una migración ajena a C01. No se altera la guía visual del equipo, aún no revisada. |
| Navigation Compose 2.9.5 con NavHost | Navegación manual con un booleano; Navigation 3 | Proporciona pila y retorno del sistema sin implementar su gestión. Se elige una versión estable fijada, sin migrar toda la plantilla a una nueva arquitectura. Dos rutas constantes sin argumentos; si aparecen argumentos, valorar rutas tipadas con serialización. |
| ViewModel de Activity + StateFlow | Estado solo en composables; LiveData | Separa estado de presentación y permite compartirlo entre destinos; se observa con `collectAsStateWithLifecycle`. El estado inicial es mínimo e inmutable desde la UI. No se implementa persistencia tras muerte de proceso. |
| Lifecycle 2.9.4 para runtime y Compose | Mezclar versiones; actualizar todas las librerías | Alinea los nuevos componentes Lifecycle con una versión estable ya presente en la caché local. Conservo las otras versiones de producción de la plantilla. Actualizo las dependencias de pruebas tras detectar la incompatibilidad de Espresso. |
| Retrofit 3.0.0 + Gson | OkHttp directo; Ktor; otra biblioteca JSON | Retrofit está exigido por C01. Gson permite configurar conversión sin añadir un plugin de serialización. Cuando existan DTOs, evaluar nullabilidad y contrato real. |
| Servicio vacío y dominio reservado `.invalid` | Inventar `/login`, `/health` o un servidor de ejemplo | A06 aún no está disponible. No hay peticiones al arrancar ni pruebas contra servicios externos; no se afirma que la API esté integrada funcionalmente. |
| Permiso INTERNET; sin HTTP en claro | Habilitar tráfico HTTP global | Prepara la red manteniendo el comportamiento seguro por defecto. Si el backend de desarrollo usa HTTP, valorar una excepción solo debug cuando se conozca la URL. |
| Un módulo y dependencias directas | Hilt, múltiples módulos, capa domain vacía | El alcance no justifica esa complejidad. El cliente queda aislado en data/remote para facilitar la integración posterior. |

## Arquitectura mínima

```text
MainActivity
  └─ Tema → VulnFollowUpApp
             ├─ AppViewModel → StateFlow → collectAsStateWithLifecycle
             └─ NavHost: Inicio ↔ Acerca de

data/remote: ApiClient → Retrofit + Gson → VulnFollowUpApi (sin métodos)
```

La capa de red está preparada pero no conecta con la UI todavía: no hay un caso de uso remoto en C01. No se añade un repositorio ficticio para aparentar integración.

## Pruebas preparadas

- `ApiClientTest`: URL relativa de una interfaz exclusiva del test, método GET y llamada no ejecutada; creación del servicio real vacío y estado inicial sin backend configurado.
- `SkeletonNavigationTest`: inicio, segunda pantalla, recreación de Activity, volver mediante botón y Atrás del sistema. Produce `c01-home.png` y `c01-about.png` en los archivos externos de la app.
- Se conservan las pruebas de ejemplo de la plantilla; no sustituyen a las pruebas de C01.

## Incidencias encontradas y resueltas

La terminal de Codex falló antes de compilar porque Java marcaba la carpeta como no escribible, aunque permitía crear archivos. Resolví la comprobación usando la interfaz de Android Studio, sin cambiar los permisos de Windows ni la instalación de Gradle.

La primera compilación desde el IDE terminó con BUILD SUCCESSFUL en 3 min 49 s. El emulador no se conectó dentro del timeout de cinco minutos, pero completó su arranque después. El segundo intento compiló en 13 s, instaló la aplicación y permitió comprobar Inicio → Acerca de → Volver al inicio manualmente.

La primera ejecución de las pruebas instrumentadas falló en Espresso 3.5.1 con `NoSuchMethodException: android.hardware.input.InputManager.getInstance`. Actualicé únicamente las dependencias AndroidX de pruebas a Espresso 3.7.0 y JUnit 1.3.0, versiones estables documentadas por Android. Conservé el fallo original en `primer-intento-Espresso-antiguo.xml`. La misma prueba de navegación pasó tras actualizar, sin reducir sus comprobaciones.

## Resultado final verificado

- `:app:assembleDebug`: superado; APK debug generado.
- `:app:testDebugUnitTest`: 3 pruebas, 0 fallos y 0 errores (2 específicas de C01 y 1 de la plantilla).
- `:app:lintDebug`: 0 errores y 18 avisos. El informe incluye principalmente recursos de la plantilla y disponibilidad de versiones nuevas; no se han ocultado los avisos ni actualizado indiscriminadamente las dependencias de producción.
- `:app:connectedDebugAndroidTest`: 2 pruebas, 0 fallos y 0 errores (navegación/recreación/retorno y contexto de la app).
- Última ejecución conjunta: BUILD SUCCESSFUL en 46 s.
- Dispositivo: Medium Phone API 37.0 (Android 17), emulator-5554.
- Arranque y navegación manual comprobados; capturas reales guardadas.
- Comentarios en primera persona añadidos a Activity, ViewModel, navegación, Retrofit y pruebas.

Los resultados detallados están en `resumen-validacion.json`, `gradle-validacion.txt`, los XML de JUnit y el informe de lint. Las capturas del IDE muestran la aplicación ejecutándose junto al código y el resultado de compilación. El test además guarda capturas del dispositivo en la carpeta externa de la app; las capturas de dispositivo no se han recuperado a este paquete.

Limitaciones: no se ha repetido en API 26, móvil físico ni máquina limpia; no se ha probado consumo de una API real porque A06 sigue pendiente. El APK es debug, no una entrega de distribución firmada.

## Evidencias que deben acompañar al cierre de #26

1. Log completo de compilación, tests y lint con salida correcta y fecha.
2. Resumen de tests JUnit y reporte instrumentado, identificando emulador/móvil y API.
3. Capturas reales de Inicio y Acerca de; opcionalmente vídeo corto de navegación y retorno.
4. Identificador del commit final, rama y PR tras acordar la ubicación Android con el equipo.
5. Instrucciones reproducidas en otra máquina o entorno limpio. Aún no realizado.
6. Relación entre requisito, archivo y prueba; este documento ya prepara esa trazabilidad.

Las capturas deben mostrar la aplicación real. No deben sustituirse por mockups. No marcar un requisito como superado por existir un test sin ejecutarlo.

## Relación con la rúbrica aportada

- Objetivos: criterios comprobables y alcance explícito.
- Justificación técnica: tabla de decisiones, alternativas y límites.
- Organización: paquetes coherentes y versiones fijadas; integración Git y estructura 12.3 pendientes de revisar.
- Documentación: README, instalación, uso, pruebas y evidencias; sin credenciales inventadas.
- Funcionamiento: compilación, arranque, navegación, tests y lint verificados en API 37. Falta contrastar la integración con el repositorio del equipo.
- Defensa: explicar NavHost/pila, alcance de ViewModel y diferencia entre configurar Retrofit y consumir una API real.
- Conclusiones: infraestructura verificada en el emulador disponible. He aprendido a distinguir los fallos de entorno de los de la aplicación y a mantener compatibles las herramientas de prueba. Como mejora de validación, propongo repetir en API 26 y en una máquina limpia; la integración de negocio queda sujeta a A06.

La rúbrica visible pesa memoria 30 %, archivos/código 20 % y presentación oral 50 %. Completar C01 no garantiza una nota global de 9–10. La captura está cortada y no contiene todos los criterios ni el apartado 12.3.

## Fuentes técnicas consultadas

- https://developer.android.com/guide/navigation
- https://developer.android.com/topic/libraries/architecture/viewmodel
- https://developer.android.com/jetpack/androidx/releases/lifecycle
- https://developer.android.com/jetpack/androidx/releases/navigation
- https://raw.githubusercontent.com/square/retrofit/3.0.0/README.md
- https://developer.android.com/jetpack/androidx/releases/test

## Pendiente de coordinación

He revisado la estructura del repositorio clonado y la guía de trabajo del equipo. Android se incorpora únicamente en `android-app/`, con documentación en `docs/`. La integración se prepara en `feature/C01-esqueleto-android`, basada en el commit inicial `7c4f52f`. No se modifican backend, desktop-client, database ni data. La revisión de un compañero y la fusión de la PR siguen pendientes. C02 se mantiene fuera de esta entrega.

## Integración en el repositorio

Las verificaciones anteriores se ejecutaron en el proyecto original de Android Studio. La copia incorporada conserva los mismos archivos Kotlin, recursos y configuración Gradle, con normalización de líneas en blanco al final de dos archivos; no se presenta como una segunda ejecución en otra máquina. El script de verificación adapta solamente la ubicación de las evidencias a la estructura del equipo. No se copian local.properties, cachés, archivos del IDE ni APK al historial Git.
