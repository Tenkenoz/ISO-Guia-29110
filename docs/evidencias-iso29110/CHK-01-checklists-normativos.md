# CHK-01 — Checklists normativos trazables

## Alcance

La carga `backend/src/main/resources/db/migration/R__04_checklists_normativos.sql` completa las 14 partes indicadas por la Tabla 6 de la guía de actividad:

- 13 ítems del Perfil Básico `29110-5-1-2`, correspondientes a todas las filas GP.1–GP.4 e IS.1–IS.6 de la Tabla 7.
- Cinco ítems propios para cada una de las otras 13 partes.
- Total: 78 ítems normativos y trazables.

## Trazabilidad

Cada ítem incluye proceso, actividad, tarea, evidencia esperada, rol responsable, referencia a la guía de actividad, URL de la ficha oficial ISO y estado `VALIDADO`. El texto es una paráfrasis propia: no se distribuyen PDFs ni se copia contenido protegido de ISO.

La guía de actividad es la fuente que define el mínimo exigible para esta entrega. Las fichas oficiales ISO se usan para identificar la parte, edición, propósito y acceso de cada documento. Una revisión docente puede corregir una paráfrasis sin cambiar la estructura ni las evaluaciones guardadas.

## Verificación

1. Ejecutar las migraciones sobre una base limpia.
2. Consultar el catálogo y abrir cada una de las 14 fichas.
3. Comprobar que cada ficha muestra su apartado y que cada ítem conserva fuente, evidencia y rol.
4. Iniciar una evaluación demo y responder C/P/NC/NA; los ítems `DEMO-*` siguen marcados como `DEMO_NO_NORMATIVO` y no se presentan como conformidad ISO.
