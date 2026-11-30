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

## Estado inicial

La tecnología, autenticación, persistencia y despliegue serán acordados por el
equipo antes de implementar los módulos. El plan, los riesgos y las evidencias se
mantienen en `docs/`.
