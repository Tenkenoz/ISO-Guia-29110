# API — planificación e implementación

## Integración de #16 con la base de `develop`

S2 está publicado por PR #57. La base `develop` integra catálogo/fuentes (#53), manual inicial (#52), métricas y reportes (#58), fichas (#59/#60), historial (#61/#62), manual actualizado (#63) y arquitectura (#64). Esta rama añade evidencias y acciones de #16; no anunciar #65 como integrado hasta verificar su merge remoto.

- `openapi.yaml`: conserva las 37 rutas planificadas; su presencia no prueba implementación.
- `openapi-implemented.yaml`: 29 rutas comprobadas en esta rama, incluidas evidencias, acciones y trazabilidad. La administración #23 y el inventario normativo completo siguen pendientes.
- Spec Kit externo: `../specs/001-iso-guia-29110/contracts/openapi.yaml` respecto al workspace de planificación. No se modificó automáticamente; cualquier sincronización debe pasar por revisión. Esta rama aclara RN-04 (todos los ítems activos NA, no solo un subconjunto respondido) y documenta `Gap.actionText` aditivo.

Base `/api/v1`. JWT real, no tokens simulados. Errores `application/problem+json`; ResponseStatusException 404 y organizaciones usan URI `/errors/not-found`.

## Administración (#23, rama `feature/jonathan-s3-integral`)

- `openapi-admin-implemented.yaml`: 12 rutas y 25 operaciones reales de
  administración (familias, normas, apartados, ítems, usuarios/roles y
  auditoría). Todas exigen rol `ADMINISTRADOR`; el contrato marca con
  `x-required-roles`. Las rutas de consulta y la baja de familia/usuarios son
  aditivas respecto de `openapi.yaml` y se identifican como tales.
- La baja de normas, apartados e ítems es lógica. Una familia con normas
  responde 409. La API no devuelve hashes ni refleja contraseñas rechazadas.
- Validación reproducible de los tres documentos:

```bash
python3 scripts/validar-contrato.py
```

El script comprueba YAML, campos mínimos, `$ref` locales y `operationId`
únicos. No sustituye una prueba de integración: las rutas se ejercitan en
`AdminApiIntegrationTest` y en `deploy/verificar-despliegue.sh`.


## Ficha de norma (#15)

- GET `/standards/{standardId}`: ficha pública con propósito, audiencia, introducción, contenido resumido, cita, URL oficial, tipo de acceso, estado de verificación y normas relacionadas. Las relaciones entrantes usan la forma inversa del tipo (p. ej. `GUIADA_POR`). Norma inactiva: 404; id no numérico: 400.
- La pantalla `/biblioteca/:codigo` consume esta ruta y acepta el id o el código de la parte. Las fechas se muestran en hora de Ecuador (`America/Guayaquil`) con formato `dd/MM/yyyy HH:mm`; la API conserva instantes UTC.

## Rutas implementadas de evaluación/métricas

- GET `/standards/{standardId}/checklist`: apartados/ítems ordenados. Los fixtures DEMO solo se cargan con perfil Spring `demo`.
- GET/POST `/assessments`, GET `/assessments/{assessmentId}` y GET `/assessments/{assessmentId}/responses`: creación/consulta de evaluaciones y respuestas. Evaluador solo propias; administrador todas.
- PUT `/assessments/{assessmentId}/responses/{itemId}`: C/P/NC/NA. Evaluador/responsable y fechas provienen de identidad/servidor.
- GET `/assessments/{assessmentId}/metrics`: percentage/state, counts, bySection, gaps.
- GET `/assessments/{assessmentId}/gaps`: proyección de P/NC; `improvementAction` contiene la acción estructurada si existe y es nulo en caso contrario; `actionText` conserva el texto legado de `respuesta.accion_mejora`.
- GET `/dashboard?organizationId=...&standardId=...`: indicadores por norma y tendencia calculada con datos visibles; evaluador no ve evaluaciones ajenas. Sin evaluación: latestAssessmentId y métricas nulas.
- GET `/assessments/{assessmentId}/report?format=pdf|xlsx`: archivo real con Content-Type y Content-Disposition. Administrador/evaluador propietario pueden exportar; consultor 403. Se leen acciones/evidencias persistidas, incluida la acción estructurada aditiva.

## Evidencias y acciones de mejora (Issue #16)

- GET/POST `/assessments/{assessmentId}/responses/{itemId}/evidences`: lista o registra enlace HTTPS externo, descripción y observación.
- POST `/assessments/{assessmentId}/responses/{itemId}/evidences/file`: carga multipart de PDF, PNG, JPEG, TXT o CSV, máximo 10 MiB; MIME y firma se comprueban. Los archivos se almacenan con UUID fuera del web root.
- PUT/DELETE `/evidences/{evidenceId}` y GET `/evidences/{evidenceId}/download`: edición de metadatos, baja y descarga con autorización; la API no devuelve la ruta física.
- GET/PUT `/assessments/{assessmentId}/responses/{itemId}/improvement-action` y GET `.../history`: una acción por respuesta P/NC, con hallazgo, descripción, prioridad, estado, responsable, fecha objetivo, observación e historial.
- Administradores y evaluadores propietarios pueden operar sobre evaluaciones en curso. El consultor no tiene escritura; el propietario ajeno recibe 403. Una evaluación finalizada rechaza cambios. Los reportes de Erick proyectan acciones estructuradas existentes y mantienen `actionText` legado.
- V6 añade metadatos de evidencia, V7 acciones e historial y V8 campos de trazabilidad de ítem. V8 inicia todo contenido actual en `PENDIENTE_VALIDACION`; los fixtures del perfil `demo` se rotulan `DEMO_NO_NORMATIVO`.

Métricas/brechas/tablero permiten consulta al consultor según REQ-01; los permisos de creación/escritura no se amplían. La interfaz no sustituye la autorización del backend.

## Historial, cierre y reapertura (#15, RF-14)

Decisión sobre la semántica histórica frente a cambios de checklist (REQ-01 RN-08, DIS-01 D-07):

- **Finalizar** — POST `/assessments/{assessmentId}/finalize` (administrador o evaluador propietario). Exige todos los ítems activos respondidos; si no, 409 con «Faltan N ítems por responder antes de finalizar». Guarda en `evaluacion` el porcentaje (dos decimales), el estado y los conteos de ese momento. Desde entonces la evaluación es de solo lectura (PUT de respuestas → 409) y métricas, tablero, tendencia, informes e historial usan ese resultado congelado aunque después cambie el checklist. El desglose por apartado, las brechas y las filas del informe salen de las respuestas guardadas de esa evaluación, no del checklist activo, así que coinciden con los totales congelados aunque después se agreguen o desactiven ítems.
- **En curso** — mientras no se finaliza, el resultado se calcula en vivo con el checklist activo, igual que antes.
- **Reabrir** — POST `/assessments/{assessmentId}/reopen` con `{"reason": "..."}` obligatorio (máx. 500), administrador o evaluador propietario; el consultor recibe 403. Antes de limpiar el resultado congelado se copia a `evaluacion_reapertura` (migración V5) con quién, cuándo, por qué y el resultado anterior. Ningún resultado cerrado se recalcula en silencio: el historial lista cada reapertura con lo que había antes.
- **Historial** — GET `/assessments/history?organizationId&standardId&status&from&to&page&size` (los tres roles; el evaluador solo ve las suyas). `from`/`to` filtran por el **día de inicio** en hora de Ecuador, ambos incluidos: toda evaluación tiene inicio y las que siguen en curso no tienen cierre. `from > to` → 400. Orden: más reciente primero. Paginado como el resto de listados: `page` base 0 y `size` de 1 a 100 (20 por defecto), con respuesta `content`, `page`, `size`, `totalElements` y `totalPages`; `page` negativo o `size` fuera de rango → 400. Cada página se arma con un número fijo de consultas (conteo, página, recuento en vivo de las que siguen en curso y reaperturas), no con varias por fila. Cada entrada indica responsable, inicio, cierre, `status`, `frozen` y reaperturas.
- **Filas sin resultado completo** — una evaluación con cierre pero sin estado o conteos guardados (cerrada antes de RF-14 o con columnas a medias) figura como FINALIZADA con `frozen: false` y se calcula en vivo en lugar de mostrar ceros. Puede reabrirse; esa reapertura queda con porcentaje y estado anteriores nulos.
- **Comparar** — GET `/assessments/compare?baseId&targetId` (los tres roles, con acceso a ambas). Misma organización y norma (si no, 400); misma evaluación dos veces → 400. Devuelve ambas entradas, `percentageDifference` (destino − base, en puntos), `stateChanged` y `trend` (MEJORA, RETROCESO o SIN_CAMBIO).
- **Fechas** — la API conserva instantes UTC; la interfaz (`/historial`, `/evaluaciones`, `/tablero`) y los informes PDF/XLSX muestran `dd/MM/yyyy HH:mm` en `America/Guayaquil`, y la tendencia del tablero usa el día de Ecuador. Regresión: 01:30 UTC del 13/12/2026 se muestra como 12/12/2026 20:30 (`FechasEcuadorTest`, `fechas.test.ts`).
- **Impacto para otras tareas** — evidencias y acciones de mejora (#16) deben rechazar cambios en evaluaciones finalizadas con el mismo 409; la revisión de roles (#23) incluye estas cuatro rutas.

Con las rutas de evidencias y acciones de #16, `openapi-implemented.yaml` documenta 29 rutas en esta rama.

## Fórmula y estados

`100*(C+0.5*P)/(T-NA)`. T cuenta todos los ítems activos de los apartados activos, incluidos sin responder. Sin respuestas/cero ítems: 0/NO_INICIADO. Si T>0 y T==NA: porcentaje nulo/SIN_ITEMS_APLICABLES. Un subconjunto NA con ítems aún sin responder no activa ese estado. Umbrales exactos antes de redondear: 0, (0,40), [40,80), [80,100), 100. UI/reporte muestran un decimal.

No se define un promedio organizacional ponderado: se devuelve el conjunto de indicadores por norma. En `trend`, las evaluaciones finalizadas usan su resultado congelado y las que siguen en curso se calculan con los ítems activos actuales (ver «Historial, cierre y reapertura»).

## Autenticación y ejecución

POST `/auth/login` (`email`, `password`), POST `/auth/refresh` con cookie HttpOnly, POST `/auth/logout` y GET `/auth/me`. Encabezado Authorization Bearer para rutas protegidas; no usar `/api/auth/login`.

Con PostgreSQL y Java 21 configurados según backend/README.md, `SPRING_PROFILES_ACTIVE=demo` habilita ítems sintéticos explícitamente NO NORMATIVOS. Si se activan usuarios demo, `AUTH_DEMO_ENABLED=true` requiere `AUTH_DEMO_PASSWORD` de al menos doce caracteres, fuera de Git. UI: `/evaluaciones`, `/tablero` e `/historial`.

Backend `./mvnw -B verify`; frontend `npm ci`, `npm test`, `npm run lint`, `npm run build`. Aceptación PostgreSQL/navegador/PDF/XLSX en [ERICK-S3-ACEPTACION](../testing/ERICK-S3-ACEPTACION.md) y relevo en [SPRINT-3-RELEVO](../coordination/SPRINT-3-RELEVO.md).

## Pendientes explícitos

El resultado global se congela al finalizar, pero no el texto del checklist: las evaluaciones finalizadas usan sus respuestas guardadas con el enunciado/apartado actuales. Con #62 queda un caso límite por corregir en #17: tras desactivar un ítem, reabrir y volver a finalizar, el desglose puede contener una respuesta que no integra los totales congelados. No hay fuente aprobada para cargar el inventario normativo de las 14 partes ni cinco ítems por norma restante: los fixtures son DEMO, no normativos. Véase [estado del contenido](../../content/checklists/README.md) y [avance de #16](../testing/ISSUE-16-IMPLEMENTATION.md). La QA integral global corresponde a Erick #17 tras integrar #23; no se sustituye con mocks. Los estados de la aplicación no son una certificación ISO.
