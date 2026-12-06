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
de datos, riesgos y planificación de pruebas. El Sprint 2 inicia la plataforma
base y los módulos obligatorios; los resultados de pruebas se publicarán solo
cuando existan evidencias reproducibles.

## Inicio local del Sprint 2

Requisitos: Java 21, Node.js 22+, Docker Compose y una copia local de
`deploy/.env.example` como `deploy/.env` con contraseñas locales no versionadas.

```bash
# Frontend
cd frontend && npm install && npm run dev

# Backend
cd backend && ./mvnw spring-boot:run

# Servicios completos (desde deploy/)
cp .env.example .env
# editar .env con valores locales
sudo docker compose up --build
```

El healthcheck del backend se publica en `http://localhost:8080/actuator/health`.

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
