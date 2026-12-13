# ISO-Guía 29110

Aplicación web extensible para consultar la familia ISO/IEC 29110 y realizar
autoevaluaciones organizacionales mediante listas de verificación.

## Objetivo

Permitir consultar estándares, registrar evaluaciones por organización, capturar
respuestas y evidencias, calcular el cumplimiento y visualizar brechas y acciones
de mejora.

## Alcance académico

- M1–M5: biblioteca, fichas, enlaces oficiales, checklist con evidencias y tablero.
- M6–M7: reportes y administración por roles para el alcance de máxima calificación.

La aplicación utilizará paráfrasis y fuentes oficiales. Este repositorio no debe
contener documentos ISO/IEC protegidos ni datos personales, contraseñas o archivos
`.env`.

## Repositorio y flujo

- `main`: versión estable y entregable.
- `develop`: integración del sprint.
- Las ramas de trabajo nacen desde `develop` y regresan mediante pull request.

Consultar [CONTRIBUTING.md](CONTRIBUTING.md) antes de iniciar una tarea.

## Decisión tecnológica y estado

La pila técnica confirmada para el proyecto es **React + Spring Boot + PostgreSQL
+ JWT + Docker Compose**. La decisión se registró al cierre del Sprint 1 en el
issue [#36](https://github.com/Tenkenoz/ISO-Guia-29110/issues/36).

El Sprint 1 entregó la documentación de inicio, arquitectura, requisitos, modelo
de datos, riesgos y planificación de pruebas. El Sprint 2 está publicado en main
mediante PR #57 y su milestone está cerrado. Ver [AV-02](docs/evidencias-iso29110/AV-02-cierre-sprint-2.md).

En esta rama, la fase E de Erick agrega métricas, tablero y reportes con aceptación
local ejecutada; requiere revisión independiente y merge antes del relevo al equipo.
Ver [relevo Sprint 3](docs/coordination/SPRINT-3-RELEVO.md) y
[pruebas/evidencia](docs/testing/ERICK-S3-ACEPTACION.md). Los ítems actuales son DEMO /
NO NORMATIVOS; no equivalen a cobertura normativa completa o certificación ISO.

## Inicio local del Sprint 2

Requisitos: JDK 21 (incluido `javac`), Node.js compatible con `frontend/package.json`,
Docker y Docker Compose. No se necesita ejecutar Docker con `sudo` si la cuenta ya
pertenece al grupo autorizado.

```bash
# Desde la raíz del repositorio
cp deploy/.env.example deploy/.env
# Editar SOLO deploy/.env: contraseñas de PostgreSQL y AUTH_JWT_SECRET.
# Para generar el secreto JWT local: openssl rand -hex 32
# No subir los valores generados a Git.
docker compose -p isoguia --env-file deploy/.env -f deploy/docker-compose.yml up -d --build --wait
```

El procedimiento completo y verificado (requisitos, variables, base de datos, usuarios
iniciales, despliegue en servidor, respaldo, actualización y solución de errores) está
en el manual técnico MT-01 ([PDF](docs/manual-tecnico/MT-01-manual-tecnico.pdf) ·
[Markdown](docs/manual-tecnico/MT-01-manual-tecnico.md)).

`AUTH_JWT_SECRET` es obligatorio; no existe un secreto de producción por defecto.
Para probar cuentas sintéticas se puede activar explícitamente `AUTH_DEMO_ENABLED`
y proporcionar `AUTH_DEMO_PASSWORD` según la guía del backend. En producción deben
estar desactivadas. `AUTH_REFRESH_COOKIE_SECURE=false` se limita al desarrollo por
HTTP; en despliegue HTTPS usar `true`. Para probar evaluaciones, métricas, reportes e historial
sin el checklist normativo, `SPRING_PROFILES_ACTIVE=demo` carga ítems sintéticos NO
NORMATIVOS; una base que arrancó con `demo` debe seguir con `demo` (MT-01 §8.2).

El frontend usa `/api/v1` a través de Nginx; las rutas SPA admiten recarga directa.
El healthcheck del backend se publica en `http://localhost:8080/actuator/health`.
Para desarrollo nativo, consultar [backend/README.md](backend/README.md) y
[frontend/README.md](frontend/README.md), incluyendo variables y proxy local.

Consultar [dependencias del Sprint 2](docs/coordination/SPRINT-2-DEPENDENCIAS.md)
antes de asignar tareas. Una implementación en una rama pendiente de revisión no
significa que sus dependientes estén desbloqueadas en `develop`.

## Evidencias de Sprint 1

- [ACT-INI — Acta de inicio](docs/evidencias-iso29110/ACT-INI-acta-inicio.md)
- [EDT-01 — Enunciado de trabajo](docs/evidencias-iso29110/EDT-01-enunciado-trabajo.md)
- [PP-01 — Plan inicial](docs/evidencias-iso29110/PP-01-plan-inicial.md)
- [ARQ-01 — Arquitectura inicial](docs/evidencias-iso29110/ARQ-01-arquitectura.md)
- [REQ-01 — Requisitos y modelo de datos](docs/evidencias-iso29110/REQ-01-requisitos-y-modelo-datos.md)
- [RSK-01 — Riesgos iniciales](docs/evidencias-iso29110/RSK-01-riesgos-iniciales.md)
- [Plan de pruebas](docs/testing/PLAN-DE-PRUEBAS.md)
- [Matriz de trazabilidad de pruebas](docs/testing/MATRIZ-DE-TRAZABILIDAD-PRUEBAS.md)
- [Registro de defectos](docs/testing/REGISTRO-DE-DEFECTOS.md)
- [AV-01 — Cierre del Sprint 1](docs/evidencias-iso29110/AV-01-cierre-sprint-1.md)

Los artefactos se integraron mediante los pull requests
[#2](https://github.com/Tenkenoz/ISO-Guia-29110/pull/2),
[#32](https://github.com/Tenkenoz/ISO-Guia-29110/pull/32),
[#33](https://github.com/Tenkenoz/ISO-Guia-29110/pull/33),
[#34](https://github.com/Tenkenoz/ISO-Guia-29110/pull/34) y
[#35](https://github.com/Tenkenoz/ISO-Guia-29110/pull/35).

## Evidencias de Sprint 2

- [DIS-01 — Diseño físico de la base de datos](docs/evidencias-iso29110/DIS-01-modelo-fisico.md)
- [CAT-01 — Catálogo inicial ISO/IEC 29110](docs/evidencias-iso29110/CAT-01-catalogo-iso29110.md)
