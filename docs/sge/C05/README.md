# C05 — Proceso de proveedores TIC

Responsable: Lucas López. Preparado el 04/11/2026 para recuperar S2 (26/10–01/11).

## Qué he modelado

He preparado un proceso interno de revisión de proveedores con un pool y tres carriles: ADMIN, sistema VulnFollowUp y ANALYST. El ADMIN revisa los datos y el contrato; el sistema valida, guarda y evalúa la regla del proyecto. Si hay riesgo, el ANALYST define y sigue las acciones correctivas. En ambos caminos se acuerda la próxima revisión y se registran las evidencias.

He utilizado una compuerta exclusiva porque se elige un solo camino, riesgo o ausencia de riesgo. El camino No es el predeterminado; el Sí tiene condición flagged = true. Todos los caminos alcanzan el evento final. El proceso es documental y no ejecutable: no despliega un motor BPMN ni implementa A12.

## Regla y decisiones pendientes

He tomado la regla del contrato A06 f0511d79d05082c250e01f6df9537c53983655ac: riesgo si (criticidad ALTA y una vulnerabilidad CRITICA ABIERTA en un activo del proveedor) o si nextReviewDate es anterior a la fecha de evaluación. La igualdad con la fecha de hoy no significa vencimiento. No amplío ABIERTA a otros estados sin acuerdo del equipo.

La asignación del registro a ADMIN respeta A06. La participación del ANALYST representa el seguimiento de la remediación; no le concede permisos de edición de proveedores. Debo confirmar con Jacobo si la revisión termina al acordar las medidas o al verificar su cierre: esta versión representa el cierre de la revisión, no garantiza que desaparezca el riesgo técnico. Programar una fecha futura por sí solo no resuelve una vulnerabilidad crítica abierta.

Esta regla funcional del proyecto no es una evaluación ni una certificación de cumplimiento legal DORA.

## Archivos

- `proveedores.bpmn`: fuente BPMN 2.0 con carriles, referencias y coordenadas DI; se puede abrir en un editor compatible con BPMN.
- `proveedores.png`: exportación legible generada a partir de los mismos nodos y flujos.
- `../../evidencias/C05/validacion.json`: comprobación estructural del XML, referencias, cobertura gráfica y caminos al fin.

He elegido BPMN frente a un diagrama de flujo genérico para expresar participantes, tareas, decisiones y secuencia. He conservado el archivo editable frente a entregar solo una imagen.

La importación en un editor BPMN y la revisión semántica por el equipo siguen pendientes. No presento la comprobación estructural como validación completa del estándar ni del proceso de negocio.

Referencia de notación: https://www.omg.org/spec/BPMN/2.0.2
