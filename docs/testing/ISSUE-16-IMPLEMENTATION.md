# Issue #16 — Implementación funcional y pendientes

## Alcance en `feature/sebastian-s3-integral`

| Requisito | Evidencia de código | Resultado comprobado | Estado actual |
|---|---|---|---|
| RF-08 archivo/enlace | `evidence/EvidenceController`, `EvidenceService`, `V6__evidence_metadata.sql`, editor en `EvaluationsPage.tsx` | Registro/consulta de enlace; carga/descarga con validación, almacenamiento privado y autorización | Implementado localmente; pendiente revisión e integración del PR |
| Seguridad RF-08 | `EvidenceService`, `EvidenceResourceController`, `SecurityConfig`, límites multipart/Nginx | 10 MiB, lista MIME/extensión permitida + firma, filename saneado, UUID fuera del web root, enlaces HTTPS públicos, dueño/admin y finalización de solo lectura | Implementación local; revisión de seguridad del proyecto #23 aún pendiente |
| RF-12 brechas/acciones | `ImprovementActionController/Service`, migración V7, `ReportingService`, `PdfReportWriter`, `XlsxReportWriter` | Acción persistente para respuestas P/NC, campos estructurados, responsable/fechas/estado e historial; se expone en gaps/reportes | Implementado localmente; pendiente revisión e integración del PR |
| Recuperación tras recarga | Interfaz `/evaluaciones` y API de evaluación/evidencia/acción | En perfil demo local, tras recargar navegador y volver a abrir evaluación se recuperaron respuesta P, enlace y acción desde PostgreSQL | Verificado una vez en instalación temporal local; entorno descartable |
| Trazabilidad de checklist | `V8__checklist_traceability.sql`, `CatalogController`, `ChecklistItemTraceability` | Esquema admite proceso, actividad, tarea, evidencia, documento/referencia/enlace y estado | Parcial: la forma de ítem admite esos datos, pero el contenido sigue pendiente |
| 14 partes de Tabla 6 + cinco ítems por norma restante | [estado de contenido](../../content/checklists/README.md) | Usuario informó que no dispone de archivos fuente; no hay fuente aprobada en el repositorio | **PENDIENTE**; no se inventó contenido normativo |
| Manual usuario PDF + fuente | `docs/manual-usuario/manual-usuario.md`, PDF homónimo | Guía de uso basada en la interfaz actual; perfil demo identificado | Borrador, capturas todavía pendientes de incorporarse al archivo |
| RNF-01 | Enlace de evaluador desde `StandardPartPage.tsx` y parámetro de auto inicio en `EvaluationsPage.tsx` | Prueba del navegador real: desde la ficha, clic **Iniciar evaluación** y clic en una respuesta; se guardó. Total: 2 clics. Ítem únicamente DEMO / NO NORMATIVO | Cumple el umbral de menos de tres clics para la organización predeterminada disponible en la sesión. PNG de evidencia pendiente de guardarse |
| QA integral posterior a #23 | Seguimiento de Issue #16 / gate Jonathan #23 | Implementación actual funcional en entorno demo local; no se sustituyó el código real de #23 por mocks | Pendiente hasta la integración real de Jonathan; no se declara completa |

## Pruebas ejecutadas en este checkout

- JDK Temurin `21.0.13.1+2`, aislado y con `JAVA_HOME` solo para el proceso de prueba.
- `./mvnw -B verify` (desde `backend/`): BUILD SUCCESS con Java 21; 103 pruebas backend, 0 fallos, 0 errores, 0 omitidas. Testcontainers levantó PostgreSQL 16.11 y ejecutó migraciones hasta V8. La prueba verificó migraciones y flujos incluidos; no afirma cobertura automatizada de reiniciar un proceso backend.
- Suite completa de frontend: 121 pruebas aprobadas en 12 archivos. `npm run lint` terminó con código 0 y 13 advertencias; `npm run build` terminó correctamente.
- `docs/api/openapi-implemented.yaml`: validación correcta, 29 rutas.
- El test focal de la pantalla cubre el registro UI de enlaces/acciones; la navegación desde la ficha y el inicio automático también tienen cobertura de interfaz.
- La sesión local demo se observó en navegador y los datos persistieron al recargar; la herramienta no guardó un archivo de imagen en el checkout. Las capturas reales para el manual y la medición RNF-01 siguen pendientes.

## Límite de integración

Esta rama contiene la implementación, no un merge a `develop`. La segunda etapa de QA de punta a punta solo procede después de que el PR de Jonathan (#23) esté integrado. La revisión de pares del PR de esta Issue #16 también está pendiente hasta que se cree y asigne.
