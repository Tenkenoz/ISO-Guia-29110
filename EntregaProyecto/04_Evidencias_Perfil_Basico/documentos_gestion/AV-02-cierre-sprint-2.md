# AV-02 — Integración y cierre del Sprint 2

Proyecto ISO-Guía 29110, Grupo 1. Responsable de integración: Erick Obando (@Tenkenoz), con asistencia de Hermes/OpenCode. Este informe documenta resultados reales y decisiones; no atribuye aprobación académica ni horas de trabajo no medidas.

## Integración aceptada

Plataforma #39/PR41, esquema #8/PR42, catálogo #11/PR43, interfaz #9/PR44, autenticación real #46/PR47 y seguimiento #49/PR50, organizaciones #10/PR48, diseño #45/PR51, biblioteca #12/PR54 y checklist/evaluación #13/PR55.

PR #55 conserva commits/autoría de Sebastián. Carlos aprobó `b42006ea82a425f8ab85c10185c852b60828d01b`; merge a develop `7d213ff0a26d766705276759a1f277217dded1d7`. PR #56 quedó cerrado como duplicado sin merge.

PR #57 promovió develop a main con aprobación independiente de Carlos, sin bypass administrativo. Merge `8c57750fe47d6f8ff6178757e0287f832943c8bd`, registrado el 12/12/2026 03:55:18 UTC (11/12/2026 en UTC-05). Árbol publicado igual al árbol probado: `7c977e1d05ce57d1926d276de1669b27b335a29c`.

Milestone Sprint 2 cerrado; lectura GraphQL verificada: cero issues abiertas y diez cerradas (#8/#9/#10/#11/#12/#13/#39/#45/#46/#49). #13 está cerrada y su Project en Done.

## Verificación ejecutada para el cierre S2

- Backend JDK 21, Docker/PostgreSQL/Testcontainers, `./mvnw -B clean verify`: 61 pruebas, cero fallos/errores/omitidas, extraídos de XML Surefire.
- Frontend: `npm ci`, 87 pruebas aprobadas, lint salida cero con ocho advertencias, build correcto.
- CI del commit integrado: run `48920058068`, backend/frontend/secret-scan SUCCESS. CI de promoción PR57 también aprobado.
- Flujo real de navegador/API/BD, errores HTTP y regresiones documentados en `docs/testing/EVALUACION-S2-ACEPTACION.md` y su evidencia; el cierre reutilizó la corrida de navegador del mismo árbol y repitió las suites. No se inventa una nueva corrida visual S2.

Defectos corregidos e integrados: búsqueda nula PostgreSQL (`lower(bytea)`), fixtures H2 no aislados, conservación del contrato planificado y errores HTTP que se redespachaban como 401. No atribuir a Sebastián el origen de la consulta de organizaciones preexistente.

## Replanificación y riesgos residuales

El usuario solicitó reemplazar 17 issues fragmentadas S3 por cuatro actividades integrales, preservando contenido y trazabilidad:

- Erick #17 absorbe #18/#19/#22/#25/#30/#31, desarrollo primero y aceptación final en su misma issue.
- Carlos #15 absorbe #24/#27.
- Sebastián #16 absorbe #20/#26/#28, incluyendo QA posterior a Jonathan.
- Jonathan #23 absorbe #21/#29.

Las 13 absorbidas se cerraron por reorganización, no por implementación, y se archivaron sus tarjetas. Las cuatro canónicas conservan responsables y criterios originales. Se usan gates de fase sin ciclos de cierre.

PR #52/#53 eran avances S3 y quedaron fuera de la promoción S2. Después se revisaron e integraron a develop como avances de #15: catálogo `dd7c345`, manual `c60d5e9`. No se declara completa la ficha/historial ni la instalación externa por integrar esos PR.

Las observaciones menores de Carlos sobre recargas de selectores y URI notFound se atienden en la fase E de Erick, con su nueva revisión pendiente. Los fixtures de checklist siguen siendo DEMO / NO NORMATIVOS, no cobertura normativa completa ni conformidad ISO.

Pendientes para entrega final: checklists/evidencias completos, ficha/historial, administración/seguridad, reportes revalidados con contenido definitivo, instalación en equipo distinto, informe APA 7 y declaración IA, manuales PDF, aceptación real y demo de diez minutos. La guía indica tres integrantes y fecha según Moodle; confirmar autorización del equipo de cuatro y fecha oficial. No hay aprobación docente, firmas ni horas que inventar.

El Sprint 2 está cerrado, no el producto final. Relevo vivo y condiciones de aceptación S3: `docs/coordination/SPRINT-3-RELEVO.md` y las issues canónicas.
