# Matriz final de trazabilidad — candidata #17

Fecha 13/12/2026; código `1b0b32f`, base `d40aaf9`. «Verificado local» no equivale a aceptación independiente. REQ01 es la fuente de requisitos; no se elimina alcance pendiente.

| Requisito | Implementación / evidencia | Estado y límite |
|---|---|---|
| RF01–04 biblioteca/fichas | Catálogo 14 fichas, API standards, UI ficha; `fourteen_fichas` en aceptación histórica y ficha actual | Función integrada; disponibilidad directa ISO 403 no concluyente; 13/14 contrastados en índice oficial |
| RF05 organizaciones | API organizaciones y assessments, flujo real E2E; pruebas backend/frontend | Verificado local |
| RF06 inventario de checklists | Jerarquía implementada y semilla de cuatro ítems demo | PENDIENTE contenido autorizado del Perfil Básico y mínimo cinco ítems de las demás partes |
| RF07 checklist | Respuestas C/P/NC/NA y prueba four_demo_items | Mecánica probada; contenido normativo definitivo NO completado |
| RF08 evidencia | Archivo/enlace por API, UTF8, descarga, propietario, reinicio y confirmación | Verificado local, fixtures sintéticos |
| RF09–10 métricas | ReportingService, casos límites/NA, todos NA/sin respuestas | Verificado local |
| RF11 tablero | DashboardPage y 35 comprobaciones E2E | Verificado local |
| RF12 acciones/brechas | ImprovementActionService, acciones estructuradas e historial, P/NC→C/NA y permisos | Verificado local con dataset sintético |
| RF13 exportación | PDF/XLSX abiertos con pypdf/openpyxl, contenido/acción real | Verificado local; faltan reportes con contenido normativo definitivo |
| RF14 historial | V10 y pruebas PostgreSQL, reapertura y doble desactivación | Verificado local; backfill no inferible declarado |
| RF15 administración | AdminApiIntegrationTest, roles/auditoría, cinco pestañas a 390 px | Verificado local |
| RNF01 usabilidad | Dos clics ficha→respuesta persistida | Medición local con sesión/organización existente |
| RNF02 persistencia | Reinicio backend, conserva archivo/respuesta/acción | Verificado local |
| RNF03 seguridad | Roles 401/403, propietario, BCrypt y controles de servidor | Casos probados; no auditoría total |
| RNF04 rendimiento | Carga ficha/checklist en laboratorio con dataset completo | PENDIENTE, no sustituir por medición sintética |
| RNF05 mantenibilidad | Git, README, contratos, manuales fuente/PDF, 120+140 pruebas | Preparado; revisión independiente pendiente |
| RNF06 portabilidad | MT01§15.2 con instalación externa | PENDIENTE segundo equipo físico |
| RNF07 accesibilidad | Teclado y móvil 390 px, capturas reales | Casos locales; no certificación de accesibilidad |

## Rúbrica M1–M7

Según REQ01: M1 biblioteca/mapa, M2 ficha y M3 acceso oficial están integrados funcionalmente, con limitaciones de fuentes/enlaces declaradas. M4 checklist/evidencias tiene mecánica probada y contenido normativo incompleto. M5 organizaciones/resultados/acciones/historial tiene pruebas locales reales. M6 reportes dispone de PDF/XLSX sintéticos regenerados. M7 administración tiene roles y operaciones probados. Los entregables transversales —manuales, informe y presentación— son candidatos; aceptación, instalación externa, ensayo y publicación revisada permanecen pendientes. No asignar puntuación docente ni un porcentaje global ficticio.
