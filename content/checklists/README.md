# Estado del contenido de checklists

## Inventario trazable

El inventario normativo se carga en `R__04_checklists_normativos.sql` con paráfrasis propias, sin reproducir documentos ISO/IEC. Incluye las 14 partes de la Tabla 6, todas las filas del Perfil Básico (`GP.1`–`GP.4` e `IS.1`–`IS.6`) y cinco ítems de preparación/verificación para cada una de las demás partes.

Cada ítem conserva `proceso`, `actividad`, `tarea`, `evidencia_esperada`, `fuente_documental`, `referencia_documental`, `fuente_url` y estado de validación. La fuente primaria enlazada es la ficha oficial de ISO; la guía de actividad ESPE1 define el alcance mínimo, la estructura de la evidencia y la regla de paráfrasis.

Los estados de trazabilidad son:

- `PENDIENTE_VALIDACION`: reservado para una fila que aún no tenga fuente o revisión suficiente.
- `VALIDADO`: reservado para datos revisados con fuente verificable.
- `DEMO_NO_NORMATIVO`: fixture sintético exclusivo del perfil `demo`, no se debe utilizar para determinar conformidad.

No se cargan PDFs protegidos ni se copia texto de ISO. La revisión del equipo/docente puede ajustar una paráfrasis o evidencia sin alterar la estructura norma → apartado → ítem ni las evaluaciones históricas.
