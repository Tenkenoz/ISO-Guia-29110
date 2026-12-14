# AV-01 — Cierre del Sprint 1

| Campo | Detalle |
|---|---|
| Código | AV-01 |
| Producto | Informe de avance y cierre del Sprint 1 |
| Proyecto | ISO-Guía 29110 (Grupo 1) |
| Sprint | 1 — Inicio y base del proyecto |
| Issue | [#36 — Consolidar decisiones, trazabilidad y evidencias de Sprint 1](https://github.com/Tenkenoz/ISO-Guia-29110/issues/36) |
| Fecha | 2 de diciembre de 2026 |
| Responsable de integración | Erick Obando (`Tenkenoz`) |
| Alcance | Documentación y evidencias del Sprint 1; no incluye ejecución de pruebas de software |

## 1. Objetivo

Dejar constancia de los artefactos realmente integrados en el Sprint 1, de las
decisiones registradas, de los riesgos residuales y de los pendientes verificables.
Este informe no sustituye el acta de inicio, no declara pruebas ejecutadas y no
atribuye aprobaciones que no consten en el repositorio.

## 2. Artefactos completados e integrados

| Artefacto | Contenido integrado | Pull request | Integración |
|---|---|---|---|
| ACT-INI | Acta de inicio, roles, acuerdos y registro de aceptación de los integrantes | [#35](https://github.com/Tenkenoz/ISO-Guia-29110/pull/35) | Merge `versión documentada` |
| EDT-01, PP-01 y RSK-01 | Enunciado de trabajo, plan inicial y registro inicial de riesgos | [#2](https://github.com/Tenkenoz/ISO-Guia-29110/pull/2) | Merge `versión documentada` |
| ARQ-01 | Arquitectura por capas, módulos, seguridad, decisiones de tecnología y tres diagramas PNG | [#32](https://github.com/Tenkenoz/ISO-Guia-29110/pull/32) | Merge `versión documentada` |
| REQ-01 | Requisitos RF-01 a RF-15, RNF-01 a RNF-07, reglas de cálculo, modelo de datos y trazabilidad | [#34](https://github.com/Tenkenoz/ISO-Guia-29110/pull/34) | Merge `versión documentada` |
| Plan y artefactos de pruebas | Plan de pruebas, matriz de trazabilidad, registro de defectos y aporte de Sebastián al acta | [#33](https://github.com/Tenkenoz/ISO-Guia-29110/pull/33) | Merge `versión documentada` |

Los binarios de los diagramas se integraron con ARQ-01 en el registro de cambio; este cierre no
modifica ni regenera binarios.

## 3. Decisiones registradas

1. **Pila técnica confirmada:** React + Spring Boot + PostgreSQL + JWT + Docker
   Compose (issue #36). La decisión quedó reflejada en README, ARQ-01, REQ-01 y el
   plan de pruebas; las propuestas restantes, como Swagger/OpenAPI e integración
   continua, conservan ese carácter.
2. **Todos los ítems No aplica:** estado **Sin ítems aplicables**, sin porcentaje y
   excluido de los promedios del tablero (REQ-01, RN-04 y D-03). No se evalúa la
   fórmula cuando `T - NA = 0`.
3. **Trazabilidad de QA:** los IDs y significados de RF-01…RF-15 y RNF-01…RNF-07 se
   toman del catálogo canónico de REQ-01; la matriz de pruebas dejó de usar
   asociaciones provisionales.
4. **Evidencias accesibles:** README enlaza los artefactos del Sprint 1 y este
   informe.

## 4. Verificación realizada y resultados

El cierre se sustenta en la revisión documental y del historial Git del repositorio.
**No se ejecutaron pruebas de software durante el Sprint 1.** Por tanto, no existen
resultados de ejecución, porcentajes de cobertura, defectos reales confirmados ni
capturas de pruebas que declarar. Los casos CP-01…CP-15 y CP-F01…CP-F13 permanecen
en estado **Pendiente de implementación/ejecución**; el registro de defectos solo
contiene un ejemplo ficticio.

No se registran aprobaciones académicas no documentadas. La revisión técnica de
ARQ-01 por Carlos Caiza quedó aprobada en el registro de cambio; la integración por Erick se
registró al fusionarlo. El ACT-INI registra la aceptación de roles y acuerdos por
los integrantes, pero no una aprobación del docente.

## 5. Tablero de GitHub Projects

El 2 de diciembre de 2026 se verificó mediante la vista pública de GitHub que existe
el proyecto **ISO-Guía 29110 — Kanban de entrega** (#1) con las columnas visibles
Backlog, Ready, In progress e In review. El token de la CLI no incluye
`read:project`, por lo que esta revisión no consultó ni modificó las tarjetas por
API ni afirma su asignación individual o su estado completo.

## 6. Riesgos residuales conocidos

La siguiente tabla conserva los riesgos de RSK-01 y agrega los identificados al
cierre. No se modifican probabilidad ni impacto sin una nueva evaluación del equipo.

| ID | Riesgo residual | Estado al cierre | Responsable |
|---|---|---|---|
| R-01 | El equipo de cuatro integrantes no esté autorizado por el docente | Vigente; la autorización no consta en el repositorio | Erick |
| R-02 | Fecha o condiciones de entrega en Moodle distintas del cronograma interno | Vigente; la fecha oficial no consta en el repositorio | Erick |
| R-03 | Contenido ISO inexacto, sin fuente o protegido | Vigente; catálogo y fichas aún no implementados | Carlos |
| R-04 | Fórmula o límites de estado incorrectos | Decisión de fórmula y todos-NA confirmada; falta implementación y pruebas de límites | Erick |
| R-05 | Integración tardía de módulos | Vigente; la implementación comienza en Sprint 2 | Erick / Jonathan |
| R-06 | Checklist incompleto o sin evidencia | Vigente; checklist aún no implementado | Sebastián |
| R-07 | Secretos, datos personales o archivos protegidos en el repositorio | Vigente; hay reglas en CONTRIBUTING, sin verificación automatizada registrada | Todos |
| R-08 | Instalación no reproducible | Vigente; manual técnico e instalación aún no disponibles | Carlos |
| R-09 | Evidencia insuficiente de aportes individuales | Vigente; existen contribuciones y PR, pero no se evaluó su suficiencia | Erick |
| R-10 | Gestión de tarjetas del tablero no verificable por API | Vigente: el tablero y sus columnas se verificaron públicamente, pero el token de CLI no tiene `read:project` para consultar o modificar tarjetas | Erick |
| R-11 | Documentos de Sprint 1 sin aprobación académica registrada | Vigente; ARQ-01 tiene revisión técnica en registro de cambio, pero no hay aprobación docente | Erick |
| R-12 | Ausencia de ejecución de pruebas | Confirmado; la matriz es planificación y declara brechas para RF-14, RNF-04 y RNF-07 | Sebastián |

## 7. Pendientes verificables

- Implementar la pila confirmada y los módulos M1–M7 en los sprints siguientes.
- Implementar la fórmula, los estados y la regla **Sin ítems aplicables** antes de
  ejecutar CP-10, CP-11 y CP-F01…CP-F13.
- Crear casos específicos para RF-14 (historial), RNF-04 (rendimiento) y RNF-07
  (accesibilidad), y ampliar la cobertura dedicada del tablero RF-11.
- Ejecutar los casos planificados y registrar versión, ambiente, resultado,
  responsable y evidencia; no declarar aprobación sin esos datos.
- Registrar una aprobación docente si corresponde y mantener la revisión cruzada de
  los siguientes artefactos mediante pull requests.
- Confirmar la autorización del equipo de cuatro integrantes, el NRC/paralelo y la
  fecha oficial de entrega en Moodle.
- Obtener `read:project` si se requiere consultar o modificar tarjetas del tablero
  por API.

## 8. Conclusión

El Sprint 1 cierra con los artefactos de planificación, arquitectura, requisitos,
riesgos y pruebas integrados mediante los registro de cambio y #35. El cierre es
documental: no hay software implementado, pruebas ejecutadas ni aprobaciones
técnicas o académicas registradas más allá de la aceptación de roles del ACT-INI.
