# Matriz de trazabilidad de pruebas — ISO-Guía 29110

## Convenciones

Esta matriz usa el catálogo canónico de requisitos de
[`REQ-01`](../evidencias-iso29110/REQ-01-requisitos-y-modelo-datos.md)
(secciones 3 y 4). Los IDs RF-01…RF-15 y RNF-01…RNF-07 conservan el significado,
módulo y criterio de aceptación definidos allí; no se usan asociaciones
provisionales. “Pendiente” significa que todavía no existe una ejecución o
evidencia registrada. Cuando no existe un caso específico, se declara la brecha de
pruebas en lugar de atribuir cobertura inexistente.

| Requisito | Definición canónica (REQ-01) | Módulo | Caso(s) | Resultado esperado | Responsable principal | Evidencia prevista | Estado |
|---|---|---|---|---|---|---|---|
| RF-01 | Listar las partes de la familia agrupadas por tipo de documento | M1 | CP-02, CP-15 | Biblioteca con el catálogo agrupado sin faltantes | Jonathan + Sebastián | Captura de biblioteca y catálogo | Pendiente |
| RF-02 | Ficha con paráfrasis propia, fuentes y enlaces | M2 | CP-02, CP-15 | Ficha con propósito, audiencia, fuentes y enlaces verificables | Carlos + Sebastián | Captura de ficha y fuentes; datos: `CatalogoFichasTest` y [CAT-01 §7–§8](../evidencias-iso29110/CAT-01-catalogo-iso29110.md#7-contenido-de-las-fichas-y-fuentes); API: `StandardDetailApiTest` y `CatalogRepositoryTest`; pantalla: `StandardPartPage.test.tsx` y navegador real [`ficha-ui.json`](evidence/s3-carlos/ficha-ui.json) con [captura](evidence/s3-carlos/ficha-desktop.png) | En curso: API y pantalla de ficha probadas (14 partes, relaciones en ambos sentidos, 404 y reintento); pendiente revisión ajena e integración |
| RF-03 | Mapa gráfico navegable de la familia | M1 | CP-15 | Cada nodo abre una ficha existente, sin enlaces rotos | Jonathan + Sebastián | Captura del mapa y navegación | Pendiente |
| RF-04 | Acceso al documento oficial con tipo de acceso | M3 | CP-02, CP-15 | Botón y etiqueta de acceso correctos; enlace verificable | Carlos + Sebastián | URL y fecha de comprobación: [ENLACES-OFICIALES.md](ENLACES-OFICIALES.md); API: `StandardDetailApiTest` (enlace, acceso y estado de fuente de las 14 partes); botón: `StandardPartPage.test.tsx` y [`ficha-ui.json`](evidence/s3-carlos/ficha-ui.json) | En curso: 14/14 enlaces verificados el 9 de diciembre de 2026; botón oficial y tipo de acceso visibles en las 14 fichas; pendiente revisión ajena, integración y nueva comprobación manual de enlaces |
| RF-05 | Registrar organizaciones o proyectos a evaluar | M5 | CP-01 | Organización ficticia creada, editada y consultable | Erick + Sebastián | [ORGANIZACIONES-S2](ORGANIZACIONES-S2.md) | Preparado en rama; pendiente revisión e integración |
| RF-06 | Lista de verificación por proceso, actividad y tarea | M4 | CP-03, CP-04 | Checklist completo y jerarquía conservada | Sebastián + Carlos | Captura de checklist | Pendiente |
| RF-07 | Respuestas Cumple, Parcial, No cumple o No aplica | M4 | CP-05, CP-06, CP-14 | Valores válidos guardados y recuperados sin duplicados | Sebastián | Ejecución y reconsulta | Pendiente |
| RF-08 | Evidencias, observación, responsable y fecha por ítem | M4 | CP-07, CP-08 | Evidencia y metadatos asociados al ítem correcto | Sebastián | Archivo o enlace ficticio y consulta | Pendiente |
| RF-09 | Cálculo de cumplimiento por norma, proceso y organización | M5 | CP-10, CP-F01…F13 | Fórmula, exclusión NA y recálculo correctos | Erick + Sebastián | Tabla de entradas y salidas | Pendiente |
| RF-10 | Estado de aplicación según el porcentaje | M5 | CP-11, CP-F01…F10 | Límites 0, 39, 40, 79, 80, 99 y 100 % con el estado esperado | Erick + Sebastián | Resultado por cada límite | Pendiente |
| RF-11 | Tablero con indicadores y gráficos del avance | M5 | CP-09, CP-10, CP-11 | Porcentaje, estado y desglose C/P/NC/NA visibles | Erick + Sebastián | Captura del tablero | Pendiente |
| RF-12 | Brechas (NC y P) con acción de mejora | M5 | CP-09 | Ítems P/NC listados con acción de mejora registrable | Sebastián + Erick | Captura del detalle de brechas | Pendiente |
| RF-13 | Exportación de reportes a PDF y hoja de cálculo | M6 | CP-12 | Reporte completo y abierto sin errores en el programa de destino | Erick + Sebastián | Archivo de reporte ficticio | Pendiente |
| RF-14 | Historial de evaluaciones para comparar avance | M5 | CP-16 | Comparación de dos evaluaciones con diferencia de porcentaje y estado | Carlos + Sebastián | Backend PostgreSQL: `HistoryPostgresIntegrationTest` (finalizar/congelar, desglose congelado tras cambiar el checklist, reabrir con motivo, filas sin resultado completo, todos NA, paginación, filtros por día de inicio en Ecuador, permisos, comparación 400/403/404) y `FechasEcuadorTest`; UI: `HistoryPage.test.tsx` y `EvaluationsPage.test.tsx`; navegador real: [`historial-ui.json`](evidence/s3-carlos/historial-ui.json) | Integrado en `develop` (#61, revisado por Erick); ajustes de paginación y desglose congelado en revisión; pendiente la validación final (#17) |
| RF-15 | Administración de normas, ítems y usuarios por rol | M7 | CP-13 | Solo el administrador modifica; otros roles reciben 403 | Jonathan + Sebastián | Matriz rol/acción y prueba negativa | Pendiente |
| RNF-01 | Usabilidad: marcar un ítem en menos de tres clics | Transversal | CA-11 | Tarea guiada completada y conteo de clics registrado | Sebastián | Protocolo y observaciones | Pendiente |
| RNF-02 | Persistencia de evaluaciones, respuestas y evidencias | M4 / transversal | CP-01, CP-05, CP-14, CP-16 | Datos conservados tras recarga o reinicio | Carlos + Sebastián | Evidencia antes y después | Pendiente |
| RNF-03 | Seguridad: hash de contraseñas y roles en el servidor | Transversal | CP-07, CP-13 | 401/403 correctos, hash verificado y sin secretos en el repositorio | Jonathan + Sebastián | Pruebas de autorización e inspección | Pendiente |
| RNF-04 | Rendimiento: ficha y checklist en menos de dos segundos | Transversal | — | Medición con catálogo inicial y checklist del Perfil Básico | Erick + Sebastián | Brecha de pruebas: falta caso y ambiente de medición | Pendiente |
| RNF-05 | Mantenibilidad: Git, README y documentación de módulos | Transversal | CA-13 | Revisión documental y de repositorio en el cierre de sprint | Todos | Checklist documental | Pendiente |
| RNF-06 | Portabilidad: instalación en un equipo distinto | Transversal | CA-12 | Instalación limpia documentada y reproducible | Carlos + Sebastián | Pasos y registro del entorno: [MT-01 §15](../manual-tecnico/MT-01-manual-tecnico.md#15-registro-de-verificación) | En curso: ejecución del autor aprobada; falta equipo distinto |
| RNF-07 | Accesibilidad: contraste, texto alternativo y teclado | Transversal | — | Revisión con lista de comprobación de accesibilidad | Jonathan + Sebastián | Brecha de pruebas: falta caso específico | Pendiente |

## Actualización durante los sprints

En cada ejecución añadir versión/commit, fecha, ambiente, estado (Aprobado,
Fallido, Bloqueado o No aplica justificado), enlace a defecto y evidencia. El
catálogo canónico es REQ-01; si cambia, actualizar de forma conjunta requisitos,
casos y esta matriz, conservar el historial de cambios y revisar que cada
requisito tenga caso y criterio observable. Los requisitos sin cobertura deben
quedar visibles como brecha de pruebas.

## Ejecución integrada de #13 — 2026-12-11

Versión probada: `e5802a0a913a57b28556bf955be82d686c306f30`.
Evidencia: [Evaluación S2 — aceptación técnica](EVALUACION-S2-ACEPTACION.md).
Esta ejecución no sustituye la matriz de alcance completo ni acredita integración pendiente.

| Requisito | Cobertura ejecutada de Sprint 2 | Resultado y límite |
|---|---|---|
| RF-06 | Selección de organización/norma y apertura de checklist desde navegador contra PostgreSQL real. | Aprobado para el flujo técnico mínimo; ítems DEMO/NO NORMATIVOS, contenido completo pendiente de #20. |
| RF-07 | Guardar C/P/NC/NA, recargar y reabrir; rechazo de valor inválido. | Aprobado localmente; revisión del equipo, CI e integración pendientes. |
| RF-08 | Observación, responsable y fecha conservados por ítem. | Cobertura parcial; no se implementan ni verifican adjuntos/enlaces de evidencia en esta entrega. |
| RNF-02 | Reconsulta UI/API y verificación independiente de cuatro respuestas en PostgreSQL. | Aprobado para evaluaciones/respuestas tras recarga; no se afirma prueba de reinicio ni de evidencias adjuntas. |
| RNF-03 | HTTP real 401 anónimo y 403 evaluador ajeno; errores 400/404/409 no limpian cookie y consulta posterior devuelve 200. | Aprobado para estos controles; no representa auditoría de seguridad completa. |
