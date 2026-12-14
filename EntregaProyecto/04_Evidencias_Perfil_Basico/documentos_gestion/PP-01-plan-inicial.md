# PP-01 — Plan inicial del proyecto

## Propósito

Organizar el desarrollo de ISO-Guía 29110 con responsabilidades trazables,
iteraciones cortas, revisión cruzada y evidencia compatible con el Perfil Básico de
ISO/IEC 29110.

## Producto y prioridades

| Prioridad | Resultado |
|---|---|
| Obligatorio | Biblioteca, fichas, acceso oficial, checklist/evidencia y tablero (M1–M5). |
| Máxima calificación | Reportes, historial y administración por roles (M6–M7). |

## Responsabilidades iniciales

| Integrante | Responsabilidad principal |
|---|---|
| Erick Obando | Liderazgo, planificación, riesgos, organizaciones, fórmula, tablero, reportes e integración. |
| Jonathan Jaguaco | Frontend, navegación, autenticación, roles, accesibilidad y CI. |
| Carlos Caiza | Requisitos, modelo de datos, catálogo, fichas, enlaces, trazabilidad y manual técnico. |
| Sebastián Lasso | Evaluaciones, checklist, evidencias, brechas, pruebas y manual de usuario. |

## Flujo de trabajo

1. Crear una issue con resultado, responsable y criterio de aceptación.
2. Actualizar `develop` y abrir una rama enfocada.
3. Implementar el cambio junto con pruebas/evidencia, documentación y trazabilidad.
4. Abrir pull request hacia `develop`; solicitar revisión ajena.
5. Integrar únicamente después de revisión y verificación.
6. Mantener `main` como versión estable; Erick coordina el cierre de sprint y el
   PR de integración cuando corresponda.

## Hitos internos de referencia

| Sprint | Resultado previsto |
|---|---|
| 1 | Plan, arquitectura, requisitos, modelo, pruebas y gobierno del repositorio. |
| 2 | Base de datos, autenticación, biblioteca, organizaciones y evaluación mínima. |
| 3 | Integración funcional, métricas, tablero, contenidos, manuales y entrega. |

La fecha de entrega oficial se confirmará en Moodle; el cronograma interno no la
sustituye.

## Decisiones y seguimiento

- Confirmada la pila base: React + Spring Boot + PostgreSQL + JWT + Docker Compose
  (Sprint 1, issue #36).
- Pendiente la estrategia de almacenamiento de evidencias.
- Confirmar autorización del equipo de cuatro integrantes.
- Confirmar NRC/paralelo y fecha de entrega oficial.

## Controles de calidad

- Fórmula y estados con pruebas de 0, 1, 39, 40, 79, 80, 99 y 100 %.
- Revisión de enlaces, fuentes, derechos de autor y acceso a contenidos.
- Validación de persistencia, permisos, accesibilidad, rendimiento e instalación.
- Matriz de trazabilidad: requisito → issue → rama/PR → prueba → evidencia.

## Entregables

Repositorio, aplicación instalable o desplegable, informe técnico, evidencias del
Perfil Básico, manual de usuario, manual técnico, reporte de ejemplo y demostración.
