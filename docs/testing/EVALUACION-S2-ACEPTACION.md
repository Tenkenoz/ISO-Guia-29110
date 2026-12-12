# Sprint 2 — Verificación integrada de evaluación y checklist

## Alcance y versión

- Issue de aceptación: #13 (RF-06 / RF-07); entrega original: PR #55.
- Commit de corrección probado: `e5802a0a913a57b28556bf955be82d686c306f30`, basado en `c92204e3ac3ee48d7a6a0a49e89347472b2e0b38`.
- Base integrada: `9bf4e44f56efe8d76be10a8c1b8e539712b04c75` (`develop`).
- Ejecución: 11 de diciembre de 2026. JDK completo 21, PostgreSQL 16 Alpine desechable, migraciones Flyway reales, frontend React/Vite y navegador Chromium. Sin mocks en la aceptación integrada.
- Correcciones asistidas por OpenCode con modelo `opencode/deepseek-v4.1-flash-free#low`, verificado con precio de entrada/salida cero en su catálogo y smoke test. Revisión técnica independiente mediante sesiones separadas; no sustituye la revisión de otro integrante.

**Estado: aceptación técnica local verificada; cierre del sprint pendiente de CI remoto, revisión de otro integrante e integración en `develop`.** Este documento no certifica un merge ni cierra #13. No se inició Sprint 3.

## Defectos y correcciones

| ID | Defecto reproducido | Corrección y regresión | Estado de entrega |
|---|---|---|---|
| S2-INT-01 | Listado sin `q` devolvía 500 en PostgreSQL (`lower(bytea)`), bloqueando el selector de organizaciones. Preexistía en `develop`. | CAST explícito del parámetro JPQL; pruebas sin búsqueda, vacía, espacios, con coincidencia/sin coincidencia, paginación e inactivas. | Regresión local aprobada; integración pendiente. |
| S2-INT-02 | CI de PR #55: colisión `organizacion.id=12` entre fixtures H2 de distintas clases. | Base H2 exclusiva para `AssessmentControllerIntegrationTest`; suite completa y regresiones previas de orden. | Regresión local aprobada; CI actualizado pendiente. |
| S2-INT-03 | El contrato compartido perdía 23 rutas planificadas fuera del alcance de #13. | `openapi.yaml` idéntico a `develop` (37 rutas); `openapi-implemented.yaml` separado (14 rutas). Referencias internas verificadas. | Corregido en esta rama; integración pendiente. |
| S2-INT-04 | HTTP real convertía errores 400/404/409 en 401 con `instance=/error` mediante redespacho de Servlet. MockMvc no detectaba este comportamiento. | Handler específico de `ResponseStatusException` a ProblemDetail, sin relajar SecurityConfig. Prueba RANDOM_PORT + PostgreSQL con login real. | Regresión local aprobada; integración pendiente. |

Para S2-INT-04 existe evidencia RED: valor inválido esperaba 400 y recibió 401 con `/error`; después de la corrección la prueba dirigida pasó. Se conservan logs originales en el directorio local de evidencia. No se inventó un fallo previo para las aserciones adicionales de continuidad de sesión, que caracterizan comportamiento existente.

## Resultados ejecutados

| Verificación | Resultado observado |
|---|---|
| Backend `./mvnw -B clean verify` con JDK 21 y Docker | 61 pruebas, 0 fallos, 0 errores, 0 omitidas; empaquetado correcto. Totales extraídos de XML Surefire. |
| Prueba dirigida `AssessmentPostgresIntegrationTest` | 2 pruebas aprobadas, sin omitidas. |
| Frontend `npm test` | 87 pruebas aprobadas en 8 archivos. |
| Frontend `npm run lint` | Salida 0; 8 advertencias existentes (no se presentan como cero advertencias). |
| Frontend `npm run build` | TypeScript y build Vite correctos. |
| Contratos OpenAPI | 37 rutas planificadas conservadas; 14 rutas del contrato implementado; referencias locales resueltas. |
| Revisión estática | Sin hallazgos confirmados de seguridad o lógica en las correcciones. Falsos positivos por contexto omitido se contrastaron con limpieza de fixtures, FK CASCADE y DTO plano. |
| `git diff --check` | Correcto. |

## Aceptación integrada RF-06 / RF-07

1. Iniciar backend con PostgreSQL desechable, migraciones reales, perfil `demo` y credenciales sintéticas generadas localmente.
2. Autenticar al evaluador por `/api/v1/auth/login` real y crear la organización ficticia `QA cierre Sprint 2` por API. La cookie real de refresh se trasladó al navegador de prueba; no se simuló la autenticación. Esta corrida no vuelve a probar el formulario visual de login.
3. Abrir `/evaluaciones`; comprobar que el selector carga organizaciones sin añadir un filtro que oculte el defecto.
4. Seleccionar la organización y la norma `29110-5-1-2`; pulsar «Iniciar evaluación». Respuesta HTTP 201.
5. Desde los controles reales del navegador, registrar cuatro respuestas C/P/NC/NA, cada una con una observación distinta. Cada PUT devuelve 200.
6. Verificar responsable y fecha de respuesta visibles.
7. Recargar la página completa, abrir la evaluación guardada y comparar respuestas, observaciones, responsable y fechas: todos los campos se conservan.
8. Consultar de forma independiente la API y PostgreSQL: cuatro filas de `respuesta`, con C/P/NC/NA y los mismos metadatos. No se usó estado de React como única evidencia de persistencia.

Evidencia depurada adjunta:

- [Estado tras guardar](evidence/s2-assessment/browser-saved.json).
- [Estado recuperado tras recarga](evidence/s2-assessment/browser-reloaded.json).
- [Resultados HTTP y respuestas persistidas](evidence/s2-assessment/http-acceptance.json).
- [Totales Surefire](evidence/s2-assessment/backend-summary.json).
- [Verificación de contratos](evidence/s2-assessment/contracts-verification.json).
- [Captura real de checklist recargado](evidence/s2-assessment/evaluation-reloaded.png).

No se observaron errores JavaScript durante la fase instrumentada de creación y guardado; no se afirma haber auditado todo el historial de consola ni el resto de pantallas.

## Errores y permisos comprobados

La regresión HTTP real usa un servidor RANDOM_PORT y PostgreSQL Testcontainers:

- 400 para valor inválido o ítem ajeno al checklist.
- 404 para evaluación u organización inexistente.
- 409 para norma sin ítems.
- 403 al consultar la evaluación de otro evaluador.
- 401 sin autenticación.
- ProblemDetail con `application/problem+json`, status e instance del endpoint original, sin trazas PostgreSQL/SQL.
- Los errores no emiten `Set-Cookie`; una consulta válida posterior con el mismo token devuelve 200. Solo el handler ya existente de refresh inválido conserva su comportamiento de limpiar cookie.

La comprobación HTTP del JAR ejecutable repitió 400/404/409/401 y confirmó la lectura válida posterior; el 403 entre evaluadores se verificó en la prueba HTTP automatizada.

## Límites y condición de cierre

Los cuatro ítems de checklist son fixtures sintéticos marcados **DEMO / NO NORMATIVOS** y se cargan únicamente con el perfil `demo`. Demuestran el flujo técnico mínimo acordado para #13; no acreditan cobertura normativa completa, conformidad ISO, carga completa de #20 ni funcionalidad de evidencias adjuntas, métricas, reportes o administración del Sprint 3.

Para cerrar Sprint 2 aún se requiere leer el CI del commit publicado, revisión de otro integrante, merge autorizado a `develop` y verificación posterior de #13, Project y milestone. La protección vigente de `develop` requiere una aprobación. No se autoaprueba una corrección propia ni se usa bypass administrativo.

Logs y revisiones locales: `/home/erickobando/.hermes/cache/scratch/iso-s2-resume/` y evidencia RED/GREEN previa en `/home/erickobando/.hermes/cache/scratch/iso-s2-fix/`. Las credenciales de los entornos desechables no se incluyen en el repositorio.
