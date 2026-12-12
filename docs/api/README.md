# API — planificación e implementación real

## Estado en `develop`

S2 está publicado por PR #57. `develop` integra el catálogo/fuentes (#53), el avance de manual (#52), la fase E de Erick con métricas, tablero y reportes (#58), la ficha de norma (#59 API, #60 interfaz) y el historial con cierre y reapertura (#61). No confundir implementación probada en una rama con entrega ya integrada.

- `openapi.yaml`: conserva las 37 rutas de planificación del equipo. Que una ruta figure ahí no significa que exista: la edición de evidencias/acciones y la administración siguen pendientes.
- `openapi-implemented.yaml`: subconjunto de 23 rutas implementadas, entre ellas las cuatro de métricas/tablero/reportes (#58), la ficha pública `GET /standards/{standardId}` (#59) y las cuatro de cierre, reapertura, historial y comparación (#61). Se preserva el resto del contrato planificado.
- Spec Kit externo: `../specs/001-iso-guia-29110/contracts/openapi.yaml` respecto al workspace de planificación. No se modificó automáticamente; cualquier sincronización debe pasar por revisión. Esta rama aclara RN-04 (todos los ítems activos NA, no solo un subconjunto respondido) y documenta `Gap.actionText` aditivo.

Base `/api/v1`. JWT real, no tokens simulados. Errores `application/problem+json`; ResponseStatusException 404 y organizaciones usan URI `/errors/not-found`.

## Ficha de norma (#15)

- GET `/standards/{standardId}`: ficha pública con propósito, audiencia, introducción, contenido resumido, cita, URL oficial, tipo de acceso, estado de verificación y normas relacionadas. Las relaciones entrantes usan la forma inversa del tipo (p. ej. `GUIADA_POR`). Norma inactiva: 404; id no numérico: 400.
- La pantalla `/biblioteca/:codigo` consume esta ruta y acepta el id o el código de la parte. Las fechas se muestran en hora de Ecuador (`America/Guayaquil`) con formato `dd/MM/yyyy HH:mm`; la API conserva instantes UTC.

## Rutas implementadas de evaluación/métricas

- GET `/standards/{standardId}/checklist`: apartados/ítems ordenados. Los fixtures DEMO solo se cargan con perfil Spring `demo`.
- GET/POST `/assessments`, GET `/assessments/{assessmentId}` y GET `/assessments/{assessmentId}/responses`: creación/consulta de evaluaciones y respuestas. Evaluador solo propias; administrador todas.
- PUT `/assessments/{assessmentId}/responses/{itemId}`: C/P/NC/NA. Evaluador/responsable y fechas provienen de identidad/servidor.
- GET `/assessments/{assessmentId}/metrics`: percentage/state, counts, bySection, gaps.
- GET `/assessments/{assessmentId}/gaps`: proyección de P/NC; `improvementAction` sigue nulo cuando no hay gestión estructurada; `actionText` contiene texto persistido de `respuesta.accion_mejora`.
- GET `/dashboard?organizationId=...&standardId=...`: indicadores por norma y tendencia calculada con datos visibles; evaluador no ve evaluaciones ajenas. Sin evaluación: latestAssessmentId y métricas nulas.
- GET `/assessments/{assessmentId}/report?format=pdf|xlsx`: archivo real con Content-Type y Content-Disposition. Administrador/evaluador propietario pueden exportar; consultor 403. Se leen acciones/evidencias ya persistidas; no se implementa su edición.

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

Con estas cuatro rutas (finalize, reopen, history, compare), `openapi-implemented.yaml` documenta 23 rutas.

## Fórmula y estados

`100*(C+0.5*P)/(T-NA)`. T cuenta todos los ítems activos de los apartados activos, incluidos sin responder. Sin respuestas/cero ítems: 0/NO_INICIADO. Si T>0 y T==NA: porcentaje nulo/SIN_ITEMS_APLICABLES. Un subconjunto NA con ítems aún sin responder no activa ese estado. Umbrales exactos antes de redondear: 0, (0,40), [40,80), [80,100), 100. UI/reporte muestran un decimal.

No se define un promedio organizacional ponderado: se devuelve el conjunto de indicadores por norma. En `trend`, las evaluaciones finalizadas usan su resultado congelado y las que siguen en curso se calculan con los ítems activos actuales (ver «Historial, cierre y reapertura»).

## Autenticación y ejecución

POST `/auth/login` (`email`, `password`), POST `/auth/refresh` con cookie HttpOnly, POST `/auth/logout` y GET `/auth/me`. Encabezado Authorization Bearer para rutas protegidas; no usar `/api/auth/login`.

Con PostgreSQL y Java 21 configurados según backend/README.md, `SPRING_PROFILES_ACTIVE=demo` habilita ítems sintéticos explícitamente NO NORMATIVOS. Si se activan usuarios demo, `AUTH_DEMO_ENABLED=true` requiere `AUTH_DEMO_PASSWORD` de al menos doce caracteres, fuera de Git. UI: `/evaluaciones`, `/tablero` e `/historial`.

Backend `./mvnw -B verify`; frontend `npm ci`, `npm test`, `npm run lint`, `npm run build`. Aceptación PostgreSQL/navegador/PDF/XLSX en [ERICK-S3-ACEPTACION](../testing/ERICK-S3-ACEPTACION.md) y relevo en [SPRINT-3-RELEVO](../coordination/SPRINT-3-RELEVO.md).

## Pendientes explícitos

Se congela el resultado de la evaluación al finalizar, no una copia del texto del checklist: el desglose y el informe de una evaluación finalizada usan sus respuestas guardadas, pero con el enunciado y el apartado actuales de cada ítem (si se edita el texto, se ve el nuevo). Caso límite: un ítem respondido y desactivado **antes** de finalizar aparece en el desglose pero no en los totales congelados, porque al finalizar solo cuentan los ítems activos. No se escribe todavía evidencia/acción estructurada. La jerarquía actual es norma → apartado → ítem; contenido completo, administración y validación final pertenecen a las tareas integrales del equipo. Los estados son una convención académica, no un dictamen de certificación ISO.
