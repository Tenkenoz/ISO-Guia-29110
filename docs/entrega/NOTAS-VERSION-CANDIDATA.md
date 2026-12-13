# Candidata de integración final — 13/12/2026

Base develop `d40aaf9`; código de correcciones `1b0b32f`. Asociada a #17. No es una release aceptada ni está publicada en main.

Cambios: separación producto/evidencia en admin, móvil sin overflow global, V10 conserva los ítems exactos de cierre, acciones legibles tras C/NA con edición restringida, errores visibles y confirmación de borrado, descripción estructurada en XLSX y manuales con capturas.

Migración: Flyway aplica V10 automáticamente sobre V1–V9. No editar migraciones aplicadas. Respaldar BD y almacenamiento de evidencias antes de desplegar; no intentar downgrade SQL destructivo. El backfill solo infiere cierres cuando todas las respuestas/conteos coinciden; casos ambiguos conservan limitación histórica hasta reapertura/finalización explícita.

Verificación: 120 pruebas backend, 140 frontend, 35 comprobaciones PostgreSQL/HTTP/Chromium y cinco pestañas móviles. Lint 19 advertencias, sin errores; build correcto. No se afirma ausencia total de vulnerabilidades ni certificación ISO.

Pendientes de aceptación: fuentes/checklists autorizados, otro equipo físico, validación humana de manuales, laboratorio RNF04, revisión ajena de #17, publicación revisada a main y ensayo real.
