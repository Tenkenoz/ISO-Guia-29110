# Sprint 2 — Dependencias y criterio de disponibilidad

## Regla de coordinación

Una tarea se comunica al equipo como lista para hacer y terminar únicamente cuando todas sus dependencias necesarias para los criterios de aceptación estén probadas, revisadas e integradas en `develop`. Un contrato, datos semilla, interfaz de demostración, rama subida o PR abierto no equivalen a funcionalidad integrada. Un avance parcial no cambia por sí solo el estado Blocked.

El estado vivo y los enlaces nativos `blocked_by` se mantienen en las issues y en el Project de GitHub. Este documento registra el orden y el reparto, no certifica merges futuros.

## Base existente

- #39: plataforma común.
- #8: esquema y migraciones.
- #11: catálogo inicial de normas (datos, no endpoints ni checklists).
- #9: interfaz base/login de demostración (no API JWT).

## Orden de entregas

| Issue | Responsable | Dependencias previas | Entrega completa |
|---|---|---|---|
| #46 | Erick Obando | #39, #8, #9 | API JWT, refresh rotativo/cookie, logout, usuario actual, integración frontend, pruebas y documentación |
| #45 | Jonathan Jaguaco | Base #9 | Diseño y componentes compartidos; no implementa API JWT |
| #10 | Erick Obando | #46; base #39/#8/#9 | API y pantalla reales de organizaciones, persistencia, permisos y pruebas |
| #12 | Jonathan Jaguaco | #45, #46; base #8/#9/#11 | API de lectura de familias/listado-búsqueda/mapa y biblioteca conectada a BD real |
| #13 | Sebastián Lasso | #46, #10, #12; base #8/#11 | Evaluación y respuestas persistidas, API/UI y carga mínima de apartados/ítems para demostrar RF-06/RF-07 |

## Límites para no crear nuevos bloqueos

- La API necesaria para #12 queda explícita en esa issue; no suponer que la entregó #11. Las fichas completas de #15 siguen en Sprint 3 y deben reutilizar los servicios existentes.
- La carga mínima de apartados/ítems para #13 pertenece a su propia entrega. El contenido completo de #20 sigue en Sprint 3; no se exige adelantar ese sprint para probar #13.
- Erick puede preparar cambios dependientes en una rama de integración aislada para este encargo. La preparación no resuelve por sí sola las dependencias: el bloqueo de cada tarea se retira únicamente tras integrar sus dependencias necesarias en `develop`.
- Las revisiones internas con agentes y las pruebas locales no sustituyen la revisión de otro integrante del equipo ni autorizan autoaprobar o fusionar PR.
- La disponibilidad de #13 debe comprobarse nuevamente tras los merges; entregar #46 y #10 por sí solo no completa #12.

## Flujo Git

Rama por issue, Conventional Commits, PR hacia `develop`, issue vinculada, pruebas reproducibles y revisión por otro integrante. No push directo a `main`/`develop`, no force-push sobre ramas compartidas y no marcar tareas como Done por publicar un PR.
