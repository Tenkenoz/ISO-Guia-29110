# AV-02 — Integración y cierre del Sprint 2

Proyecto ISO-Guía 29110, Grupo 1. Responsable de integración: Erick Obando (@Tenkenoz), con asistencia de Hermes/OpenCode. Este informe documenta resultados reales y decisiones; no atribuye aprobación académica ni horas de trabajo no medidas.

## Integración aceptada

Plataforma #39/registro de cambio, esquema #8/registro de cambio, catálogo #11/registro de cambio, interfaz #9/registro de cambio, autenticación real #46/registro de cambio y seguimiento #49/registro de cambio, organizaciones #10/registro de cambio, diseño #45/registro de cambio, biblioteca #12/registro de cambio y checklist/evaluación #13/registro de cambio.

registro de cambio conserva contribuciones/autoría de Sebastián. Carlos aprobó `versión documentada`; merge a develop `versión documentada`. registro de cambio quedó cerrado como duplicado sin merge.

registro de cambio promovió develop a main con aprobación independiente de Carlos, sin bypass administrativo. Merge `versión documentada`, registrado el 12/12/2026 03:55:18 UTC (11/12/2026 en UTC-05). Árbol publicado igual al árbol probado: `versión documentada`.

Milestone Sprint 2 cerrado; lectura GraphQL verificada: cero issues abiertas y diez cerradas (#8/#9/#10/#11/#12/#13/#39/#45/#46/#49). #13 está cerrada y su Project en Done.

## Verificación ejecutada para el cierre S2

- Backend JDK 21, Docker/PostgreSQL/Testcontainers, `./mvnw -B clean verify`: 61 pruebas, cero fallos/errores/omitidas, extraídos de XML Surefire.
- Frontend: `npm ci`, 87 pruebas aprobadas, lint salida cero con ocho advertencias, build correcto.
- CI del contribuciones integrado: run `48920058068`, backend/frontend/secret-scan SUCCESS. CI de promoción registro de cambio también aprobado.
- Flujo real de navegador/API/BD, errores HTTP y regresiones documentados en el repositorio y su evidencia; el cierre reutilizó la corrida de navegador del mismo árbol y repitió las suites. No se inventa una nueva corrida visual S2.

Defectos corregidos e integrados: búsqueda nula PostgreSQL (`lower(bytea)`), fixtures H2 no aislados, conservación del contrato planificado y errores HTTP que se redespachaban como 401. No atribuir a Sebastián el origen de la consulta de organizaciones preexistente.

## Replanificación y riesgos residuales

El usuario solicitó reemplazar 17 issues fragmentadas S3 por cuatro actividades integrales, preservando contenido y trazabilidad:

- Erick #17 absorbe #18/#19/#22/#25/#30/#31, desarrollo primero y aceptación final en su misma issue.
- Carlos #15 absorbe #24/#27.
- Sebastián #16 absorbe #20/#26/#28, incluyendo QA posterior a Jonathan.
- Jonathan #23 absorbe #21/#29.

Las 13 absorbidas se cerraron por reorganización, no por implementación, y se archivaron sus tarjetas. Las cuatro canónicas conservan responsables y criterios originales. Se usan gates de fase sin ciclos de cierre.

registro de cambio eran avances S3 y quedaron fuera de la promoción S2. Después se revisaron e integraron a develop como avances de #15: catálogo `versión documentada`, manual `versión documentada`. No se declara completa la ficha/historial ni la instalación externa por integrar esos PR.

Las observaciones menores de Carlos sobre recargas de selectores y URI notFound se atienden en la fase E de Erick, con su nueva revisión pendiente. Los fixtures de checklist siguen siendo DEMO / NO NORMATIVOS, no cobertura normativa completa ni conformidad ISO.

Pendientes para entrega final: checklists/evidencias completos, ficha/historial, administración/seguridad, reportes revalidados con contenido definitivo, instalación en equipo distinto, informe APA 7 y declaración IA, manuales PDF, aceptación real y demo de diez minutos. La guía indica tres integrantes y fecha según Moodle; confirmar autorización del equipo de cuatro y fecha oficial. No hay aprobación docente, firmas ni horas que inventar.

El Sprint 2 está cerrado, no el producto final. Relevo vivo y condiciones de aceptación S3: el repositorio y las issues canónicas.
