# Estado del contenido de checklists

## Pendiente de fuente aprobada

No se recibió ni se encontró en el repositorio una fuente documental aprobada para construir el inventario normativo pedido por Issue #16. Por tanto, no se cargan paráfrasis, tareas ni evidencias esperadas como si fueran texto oficial de ISO/IEC 29110.

Las 14 partes de Tabla 6 (GP.1–GP.4, IS.1–IS.6 y las partes restantes) y el mínimo de cinco ítems para las otras normas permanecen pendientes de contrastar con la fuente y la edición correctas. La Issue #16 incorpora campos de trazabilidad (`proceso`, `actividad`, `tarea`, `evidencia_esperada`, fuente y referencia) y estado de validación:

- `PENDIENTE_VALIDACION`: valor inicial; fuente y contenido no han sido aprobados.
- `VALIDADO`: reservado para datos revisados con fuente verificable.
- `DEMO_NO_NORMATIVO`: fixture sintético exclusivo del perfil `demo`, no se debe utilizar para determinar conformidad.

No cambiar un ítem a `VALIDADO` sin anotar fuente, referencia verificable, edición y revisión humana. La migración V8 no fabrica ítems ni altera la estructura vigente norma → apartado → ítem.

Para completar el inventario se necesitan los documentos o referencias de Tabla 6 aprobados por el equipo docente/proyecto. Hasta recibirlos, queda bloqueada la carga normativa, no el desarrollo del esquema de trazabilidad ni el flujo técnico de evaluación.
