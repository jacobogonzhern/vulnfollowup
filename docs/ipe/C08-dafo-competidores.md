# C08. DAFO y análisis de tres competidores

Responsable: Lucas López. Semana 4 (9-15/11/2026). Recuperación: 17/11/2026. Versión 1.0, pendiente de revisión del equipo.

## 1. Qué he hecho y para qué

He preparado el DAFO y he comparado VulnFollowUp con DefectDojo, Faraday y Greenbone Community Edition. Parto del Lean Canvas C02: ayudar a equipos pequeños de TI y seguridad a saber qué vulnerabilidades tienen, qué es prioritario, quién se ocupa y en qué estado está.

El objetivo es orientar el producto hacia una necesidad concreta. Es una comparación documental con fuentes oficiales consultadas el 17/11/2026. No he instalado ni probado estos productos. Las valoraciones comerciales y de facilidad de uso son hipótesis, no resultados medidos.

VulnFollowUp es un prototipo académico. Web, Android, importación, seguimiento y proveedores pertenecen al alcance previsto; no presento todo ese alcance como implementado. No es un escáner ni una certificación de cumplimiento DORA.

## 2. Análisis DAFO

Fortalezas y debilidades son internas. Oportunidades y amenazas corresponden al entorno. Las oportunidades comerciales requieren validación.

| Tipo | Factor | Consecuencia |
| --- | --- | --- |
| Fortaleza F1 | Alcance centrado en activos, vulnerabilidades, responsables y estados. | Podemos organizar el producto alrededor de un flujo concreto. La claridad de uso debe comprobarse. |
| Fortaleza F2 | Contrato API A06 y separación de backend y clientes. | Facilita mantener coherentes web y Android y preparar pruebas sin duplicar reglas. |
| Fortaleza F3 | Modelo que relaciona vulnerabilidades, activos y proveedores. | Base para mostrar el contexto de un hallazgo cuando estén implementadas las consultas. |
| Fortaleza F4 | Tareas, ramas y evidencias de desarrollo. | Permite distinguir lo preparado, probado e integrado. |
| Debilidad D1 | Sin piloto ni clientes reales. | No conocemos utilidad efectiva, adopción o disposición a pagar. |
| Debilidad D2 | Tres estudiantes y tiempo limitado. | Priorizar el flujo mínimo antes de ampliar funciones. |
| Debilidad D3 | Dependencias API-Android y entregas sin integrar. | C06 y C07 no pueden darse por integradas mientras falten sus requisitos. |
| Debilidad D4 | Sin catálogo amplio de conectores ni soporte operativo demostrado. | No podemos ofrecer las garantías de un producto consolidado. |
| Oportunidad O1 | Posible necesidad de sustituir hojas de cálculo y correos por seguimiento estructurado. | Hipótesis de C02: contrastar con responsables de TI antes de asumir demanda. |
| Oportunidad O2 | Posible utilidad de consultar el seguimiento en Android. | Comprobar si aporta valor frente a consultar la web. |
| Oportunidad O3 | Los escáneres generan resultados que después necesitan seguimiento. | Explorar importaciones futuras sin desarrollar un escáner propio. |
| Amenaza A1 | Alternativas abiertas y gratuitas. | Una cuota por licencia, por sí sola, sería difícil de justificar. |
| Amenaza A2 | Competidores con más funciones e integraciones. | No intentar igualar su catálogo dentro del plazo académico. |
| Amenaza A3 | Los datos de seguridad exigen confianza y continuidad. | Fallos de acceso o pérdida de información pueden impedir la adopción. |
| Amenaza A4 | Cambiar de herramienta cuesta tiempo y aprendizaje. | Un equipo puede mantener su sistema actual aunque vea mejoras. |

## 3. Tres competidores

### 3.1. DefectDojo: competencia directa

Su edición Open-Source es gratuita y autoalojada. Importa resultados de herramientas de seguridad, trata duplicados y sigue hallazgos hasta su remediación. Pro añade automatización, conectores y soporte comercial [1].

Se solapa con nuestra centralización y seguimiento. Su amplitud de integraciones es una referencia competitiva. Nuestra posible diferenciación sería un flujo acotado para equipos pequeños y acceso Android, pendiente de validar. No afirmo que sea difícil de usar ni que carezca de acceso móvil: no lo he comprobado.

### 3.2. Faraday: competencia directa y colaboración

Se presenta como entorno multiusuario de pentesting y gestión de vulnerabilidades. Dispone de Community gratuita y abierta y ediciones comerciales con funciones adicionales [2]. La documentación describe búsqueda, filtros y gestión de hallazgos [3]. No atribuyo todas las funciones de la documentación general a Community.

Comparte la organización del trabajo sobre vulnerabilidades. Su enfoque colaborativo es una referencia para responsables y estados. Podemos centrarnos en el seguimiento cotidiano posterior al hallazgo, pero no es una ventaja exclusiva ni demuestra superioridad.

### 3.3. Greenbone Community Edition: solapamiento parcial

Incluye escáneres, el gestor gvmd y la interfaz web Greenbone Security Assistant. gvmd centraliza resultados y controla permisos y tareas. OpenVAS ejecuta pruebas sobre sistemas objetivo utilizando feeds de vulnerabilidades [4].

Compite parcialmente en gestión, aunque la detección queda fuera de nuestro alcance. También podría ser una fuente para una futura importación; esa integración no existe actualmente. Community y Enterprise tienen componentes y feeds diferenciados y no son ofertas equivalentes.

### 3.4. Comparación resumida

| Criterio | DefectDojo | Faraday | Greenbone Community | VulnFollowUp |
| --- | --- | --- | --- | --- |
| Enfoque | Agregación y remediación. | Pentesting colaborativo y gestión. | Escaneo y gestión de resultados. | Seguimiento académico de vulnerabilidades y activos. |
| Solapamiento | Directo. | Directo. | Parcial; posible complemento. | Producto en construcción. |
| Oferta | Open-Source y Pro [1]. | Community y comercial [2]. | Community; Enterprise diferenciada [4]. | Sin oferta comercial validada. |
| Referencia para nosotros | Importación y duplicados. | Colaboración, búsqueda y filtros. | Separar detección y seguimiento. | Flujo mínimo trazable. |
| Diferenciación por probar | Flujo acotado a equipos pequeños. | Seguimiento cotidiano sencillo. | Gestión sin desarrollar un escáner. | Android y contexto de proveedores como hipótesis. |

No he comparado precios comerciales, cifras de integraciones ni aplicaciones móviles. Una función no citada significa no verificada, no inexistente. Las ediciones abiertas también requieren alojamiento, configuración y mantenimiento.

## 4. Decisiones a partir del DAFO

| Cruce | Acción propuesta | Comprobación pendiente |
| --- | --- | --- |
| F1 + O1 | Priorizar localizar un hallazgo, conocer responsable y entender estado. | Observar aciertos, tiempo y dificultades con usuarios. |
| F2 + D3 | Resolver A09, C06 y C07 en orden. | Pruebas reales separadas de datos simulados. |
| F3 + A2 | Mostrar contexto de activos y proveedores sin ampliar a escaneo. | Revisar alcance y demostrar un caso completo cuando exista. |
| D1 + O1 | Entrevistar a responsables de TI sobre su proceso actual. | Registrar respuestas reales sin sugerir la solución. |
| D4 + A1 | Contrastar si implantación, formación o soporte justificarían un pago. | Validar con el comprador; no fijar precios en C08. |
| D2 + A3 | Priorizar permisos, coherencia de datos y trazabilidad. | Pruebas de acceso y revisión del recorrido completo. |

Mantengo el segmento C02 como hipótesis. No podemos defender una ventaja por ser baratos, tener Android o incluir proveedores sin demostrar primero que eso importa a los usuarios.

## 5. Plan de validación y efecto sobre C02

Propongo entrevistar a tres responsables de TI o seguridad y observar después una prueba con el prototipo. Es un plan, no trabajo realizado. Preguntaré cómo reciben hallazgos, asignan responsables, verifican cierres y qué herramientas usan.

La prueba será localizar un hallazgo prioritario, identificar al responsable y consultar el detalle. Antes acordaremos el criterio de prioridad y la evidencia necesaria para verificar un cierre. No hay aún entrevistas, métricas, ventas ni ahorro demostrado.

C02 conserva su propuesta de seguimiento claro. C08 añade dos condiciones: la simplicidad y el valor móvil deben medirse; el modelo de ingresos debe explicar qué aporta frente a alternativas gratuitas. No considero una ventaja difícil de copiar ninguna función aislada.

## 6. Fuentes oficiales

Consultadas el 17/11/2026. Documentación viva; puede cambiar.

[1] DefectDojo. Feature comparison. https://docs.defectdojo.com/get_started/about/defectdojo_versions/

[2] Faraday. Frequently Asked Questions. https://docs.faradaysec.com/FAQ/

[3] Faraday. Vulnerability Management. https://docs.faradaysec.com/Vulns/

[4] Greenbone. Community Documentation: Background / Architecture. https://greenbone.github.io/docs/latest/background

Fuentes internas: Lean Canvas C02 de la memoria y Mapa_tareas_VulnFollowUp.pdf. C08 pertenece a la semana 4 y depende de C02.

## 7. Uso de IA

He utilizado Codex/ChatGPT para revisar el contexto, consultar fuentes y estructurar este análisis. Debo revisar y comprender las propuestas antes de la defensa. La revisión del equipo sigue pendiente. No he realizado entrevistas ni pruebas de los productos comparados.

## 8. Seguimiento de C06 y C07 al 17/11/2026

- C06, semana 4: listado Android con carga, error y vacío. Depende de C03 y A09. Pendiente; no se acredita integración con la API de vulnerabilidades.
- C07, semana 5: filtros y detalle Android. Depende de C06. Pendiente por dependencia; esta entrega documental no implementa C07.
- A05 está fusionada mediante PR #49 y A07 mediante PR #52. Esto no acredita A09. C01 y C03 siguen en PR #37 y #42 pendientes de integración.
- Orden: disponer de A09 y resolver C01/C03; terminar C06; implementar C07; probar el recorrido real y añadir evidencias a la memoria.
- Criterios preparados para C07: combinar y limpiar filtros conforme a A06; abrir el detalle seleccionado; volver conservando contexto; carga, vacío, error y reintento; respuestas 401, 403 y 404 según contrato. Son criterios propuestos, no pruebas ejecutadas.
