# Matriz final de trazabilidad — integración #17

Fecha 13/12/2026; código `versión documentada`, base publicada `versión documentada`; ampliación en registro de cambio. «Verificado local» no equivale a aceptación independiente. REQ01 es la fuente de requisitos; no se elimina alcance pendiente.

| Requisito | Implementación / evidencia | Estado y límite |
|---|---|---|
| RF01–04 biblioteca/fichas | Catálogo 14 fichas, API standards, UI ficha; `fourteen_fichas` en aceptación histórica y ficha actual | Función integrada; disponibilidad directa ISO 403 no concluyente; 13/14 contrastados en índice oficial |
| RF05 organizaciones | API organizaciones y assessments, flujo real E2E; pruebas backend/frontend | Verificado local |
| RF06 inventario de checklists | 78 ítems académicos en14 partes, procedencia CSV y tres regresiones PostgreSQL | Cobertura académica estructural probada; no equivale a todas las tareas del texto íntegro ISO |
| RF07 checklist | Respuestas C/P/NC/NA y prueba basic_13_academic_items y fourteen_parts_78_items | Mecánica probada; contenido normativo definitivo NO completado |
| RF08 evidencia | Archivo/enlace por API, UTF8, descarga, propietario, reinicio y confirmación | Verificado local, fixtures sintéticos |
| RF09–10 métricas | ReportingService, casos límites/NA, todos NA/sin respuestas | Verificado local |
| RF11 tablero | DashboardPage y 36 comprobaciones E2E | Verificado local |
| RF12 acciones/brechas | ImprovementActionService, acciones estructuradas e historial, P/NC→C/NA y permisos | Verificado local con dataset sintético |
| RF13 exportación | PDF/XLSX abiertos con pypdf/openpyxl, contenido/acción real | Verificado local; reporte actual de13 ítems académicos; no certificación normativa |
| RF14 historial | V10 y pruebas PostgreSQL, reapertura y doble desactivación | Verificado local; backfill no inferible declarado |
| RF15 administración | AdminApiIntegrationTest, roles/auditoría, cinco pestañas a 390 px | Verificado local |
| RNF01 usabilidad | Dos clics ficha→respuesta persistida | Medición local con sesión/organización existente |
| RNF02 persistencia | Reinicio backend, conserva archivo/respuesta/acción | Verificado local |
| RNF03 seguridad | Roles 401/403, propietario, BCrypt y controles de servidor | Casos probados; no auditoría total |
| RNF04 rendimiento | 220 muestras locales, entorno y datos CSV/JSON | Diagnóstico realizado; laboratorio no acreditado |
| RNF05 mantenibilidad | Git, README, contratos, manuales fuente/PDF, 125+140 pruebas | Preparado; revisión independiente pendiente |
| RNF06 portabilidad | MT01§15.2 con instalación externa | PENDIENTE segundo equipo físico |
| RNF07 accesibilidad | Teclado y móvil 390 px, capturas reales | Casos locales; no certificación de accesibilidad |

## Rúbrica M1–M7

Según REQ01: M1 biblioteca/mapa, M2 ficha y M3 acceso oficial están integrados funcionalmente, con limitaciones de fuentes/enlaces declaradas. M4 tiene mecánica y78 ítems académicos probados; no acredita el texto normativo completo. M5 organizaciones/resultados/acciones/historial tiene pruebas locales reales. M6 reportes dispone de PDF/XLSX sintéticos regenerados. M7 administración tiene roles y operaciones probados. Los entregables transversales están actualizados. registro de cambio–71 ya se integraron; la ampliación registro de cambio requiere su propia revisión/promoción. Aceptación, instalación externa, laboratorio y ensayo no se inventan. No asignar puntuación docente ni un porcentaje global ficticio.
