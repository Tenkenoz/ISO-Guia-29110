# CHK-01 — Checklists académicos trazables

## Inventario probado

R__04_checklists_normativos.sql carga78 ítems para14 partes:13 filas del ejemplo obligatorio de Tabla7 de la guía docente y cinco controles de preparación por cada una de las otras13 partes. PostgreSQL y API verifican conteos, códigos GP.1–GP.4/IS.1–IS.6 y metadatos de fuente/evidencia. No se presenta esa cantidad como todas las tareas del texto íntegro ISO.

## Procedencia y límites

Fuente efectivamente consultada:guía de actividad ESPE, §§5–6/tablas6–7. Los13 ítems del Perfil Básico son paráfrasis de las filas de Tabla7. Los65 restantes son controles académicos propios de preparación/conocimiento relacionados con la parte y su ficha oficial; las fichas no contienen por sí solas todo el texto de la norma. Las URL identifican los documentos, no acreditan acceso al texto protegido ni validación normativa independiente.

La carga inicial usa PENDIENTE_VALIDACION, no VALIDADO automático. La revisión posterior se registra en administración. Reaplicar el SQL conserva las bajas y el estado de validación existente. No se copian PDFs protegidos.

## Convivencia y migración

Los cuatro fixtures DEMO previos se conservan pero se desactivan junto a su apartado. No se mezclan con13 ítems académicos en una evaluación nueva. No se eliminan respuestas ni evidencias. Los cierres previos mantienen su membresía V10; una evaluación abierta o reabierta usa el catálogo activo ampliado y exige completar las respuestas correspondientes.

## Evidencia

Tres regresiones nuevas en ChecklistsAcademicosPostgresTest (RED/GREEN real); backend125, frontend140 y36 comprobaciones API/navegador. Resultado y cobertura por parte en docs/testing/evidence/s3-checklists/. Base V11 conservada. Código9441b38; registro de cambio , sin afirmar despliegue previo.
