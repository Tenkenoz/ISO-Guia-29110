# Sprint 3 — Relevo de la fase E de Erick (#17)

## Estado y frontera de aceptación

El Sprint 2 está publicado en `main` por PR #57 (`8c57750`) y su milestone está cerrado. Los PR de Carlos #53 (catálogo/fuentes, `dd7c345`) y #52 (manual técnico y volumen, `c60d5e9`) están integrados en `develop`. Son avances parciales de #15, no la ficha/historial/instalación externa terminados.

Esta rama implementa la fase E de #17: RF-09/RF-10, RF-11 y RF-13. Tiene pruebas locales y evidencia real; **requiere revisión de Carlos o Jonathan y merge a develop para habilitar el relevo C**. No se autoaprueba ni se cierra #17: la fase F de aceptación final depende de las entregas del equipo.

## Contrato de integración disponible

Base `/api/v1`, JWT real. Se conservan 37 rutas planificadas en `docs/api/openapi.yaml`; el subconjunto implementado incorpora 18 rutas en `openapi-implemented.yaml`.

| Operación | Contrato | Acceso |
|---|---|---|
| GET `/assessments/{assessmentId}/metrics` | assessmentId, percentage nullable, state, counts, bySection, gaps | Administrador cualquiera; evaluador propias; consultor lectura |
| GET `/assessments/{assessmentId}/gaps` | assessmentId, gaps | Mismas reglas de lectura |
| GET `/dashboard?organizationId=...&standardId=...` | organization, generatedAt, standards con latestAssessmentId/counts/percentage/state/trend | Tres roles; evaluador solo su historial |
| GET `/assessments/{assessmentId}/report?format=pdf\|xlsx` | archivo real, Content-Type y Content-Disposition | Administrador y evaluador propietario; consultor 403 |

Regla canónica REQ-01: `100*(C+0.5*P)/(T-NA)`; T incluye todos los ítems activos, también sin responder. Los umbrales se aplican antes de redondear: 0 No iniciado, (0,40) En inicio, [40,80) En progreso, [80,100) Casi conforme, 100 Conforme. Todos NA solo cuando T>0 y T=NA: porcentaje nulo/SIN_ITEMS_APLICABLES. Un subconjunto NA con ítems sin responder NO es todos NA. Cero ítems/sin respuestas devuelve 0/No iniciado. UI muestra un decimal; no calcula indicadores. No se inventa promedio ponderado organizacional; se muestran indicadores por norma.

`counts`: totalItems, answeredItems, applicableItems, evaluatedApplicableItems, c, p, nc, na. Secciones: sectionId, sectionCode, sectionName, percentage/state y conteos. `gaps` incluye P/NC, observación, `improvementAction:null` y campo aditivo `actionText` cuando existe `respuesta.accion_mejora`. La gestión estructurada de acciones todavía no existe: no fabricar responsable/fecha/estado. El reporte lee evidencias persistidas de `evidencia` sin revelar `ruta` del servidor.

El tablero y la tendencia son proyecciones actuales; **no son snapshots históricos congelados**. La semántica de cierre/reapertura/versionado queda por completar con Carlos. No cambiar silenciosamente esa semántica al integrar historial.

## Orden y responsables, una issue por persona

1. Erick #17: terminar revisión y merge de fase E; mantener issue abierta para F.
2. Carlos #15: ficha API/UI y botón oficial, historial comparativo/snapshots acordados, trazabilidad y manual PDF actualizado. PR #52/#53 ya son base integrada. V4 está ocupada; verificar V5 antes de usarla. Completar MT-01 §15.2 en equipo distinto con resultado real, no otro contenedor del mismo host. Verificar enlaces desde navegador: el intento HTTP de esta revisión obtuvo 403/NO_CONCLUYENTE en 14 enlaces, no una verificación nueva exitosa.
3. Sebastián #16: evidencias/acciones editables, cobertura completa GP.1–GP.4 e IS.1–IS.6 y cinco ítems por norma restante, manual PDF y QA funcional. Reutilizar `accion_mejora`/`evidencia` y comunicar cualquier ampliación de DTO a reportes. Datos QA sembrados por SQL en la evidencia solo prueban lectura, no implementan su API.
4. Jonathan #23: administración/RBAC, accesibilidad y CI/seguridad de todo el producto. No sustituir autorización del backend por controles visuales.
5. Sebastián vuelve a QA global dentro de #16 después de Jonathan; Erick vuelve a aceptación F dentro de #17. No crear ciclos `blocked_by` esperando cierre total de #17/#16.

Ningún dependiente se anuncia listo para hacer y terminar por tener contrato, mocks, tests aislados o PR abierto. Registrar gate con revisión, SHA/PR integrado y evidencia. Las cuatro issues conservan su alcance original y los textos de las 13 absorbidas.

## Comprobación y límites

Ver [ERICK-S3-ACEPTACION](../testing/ERICK-S3-ACEPTACION.md): suite integrada, PostgreSQL real, reinicio, navegador móvil/escritorio, PDF y XLSX abiertos con parsers independientes. Los datos son sintéticos/DEMO y no acreditan conformidad ISO ni calificación académica. RNF-04 sigue pendiente en su ambiente literal de laboratorio y con ficha completa; tiempos HTTP locales no lo sustituyen.

La fase F debe regenerar reportes con contenido definitivo, completar manuales e informe APA 7/declaración de IA, validar instalación externa, contrastar rúbrica, recopilar aceptación real, ensayar demo de diez minutos y promover a main mediante PR revisado. No inventar horas, firmas, aprobaciones docentes ni aportes de compañeros.
