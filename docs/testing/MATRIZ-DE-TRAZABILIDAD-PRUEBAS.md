# Matriz de trazabilidad de pruebas — ISO-Guía 29110

## Convenciones

Esta matriz es una línea base inicial. El enunciado del Sprint pide los IDs
RF-01…RF-15 y RNF-01…RNF-07, pero el catálogo con sus definiciones no estaba en
los archivos de `develop` ni en los documentos de planificación inspeccionados.
Por tanto, la columna “asociación de trabajo” es provisional y **no reemplaza la
definición oficial**. Carlos (requisitos) debe cotejar IDs, nombres y criterios con
el catálogo acordado; Sebastián actualizará casos y trazabilidad después de esa
validación. “Pendiente” significa que todavía no existe ejecución/evidencia.

| Requisito | Asociación de trabajo provisional — validar | Módulo | Caso(s) | Resultado esperado | Responsable principal | Evidencia prevista | Estado |
|---|---|---|---|---|---|---|---|
| RF-01 | Registrar organizaciones | M4 | CP-01 | Organización ficticia creada y consultable | Sebastián + responsable del módulo | Registro de ejecución y captura depurada | Pendiente |
| RF-02 | Consultar ficha de norma | M2 | CP-02, CP-15 | Ficha identificada con fuente/edición | Carlos + Sebastián | Captura de ficha y fuente oficial | Pendiente |
| RF-03 | Acceder a fuente oficial | M3 | CP-02, CP-15 | Enlace oficial verificable y acceso descrito | Carlos + Sebastián | URL y fecha de comprobación | Pendiente |
| RF-04 | Iniciar evaluación | M4 | CP-03 | Evaluación ligada a organización y norma | Sebastián | Registro y consulta posterior | Pendiente |
| RF-05 | Visualizar checklist | M4 | CP-04 | Ítems completos ligados a evaluación/norma | Sebastián + Carlos | Captura de checklist | Pendiente |
| RF-06 | Registrar respuestas C/P/NC/NA | M4 | CP-05, CP-06 | Solo valores válidos; respuesta persiste | Sebastián | Ejecución y evidencia del valor guardado | Pendiente |
| RF-07 | Adjuntar/consultar evidencia | M4 | CP-07 | Evidencia autorizada ligada al ítem | Sebastián + responsable backend | Referencia/archivo ficticio depurado | Pendiente |
| RF-08 | Registrar observaciones | M4 | CP-08 | Nota asociada al ítem y persistente | Sebastián | Consulta posterior de la nota | Pendiente |
| RF-09 | Identificar brechas | M5 | CP-09 | Ítems P/NC visibles para seguimiento | Sebastián + Erick | Captura del detalle de brechas | Pendiente |
| RF-10 | Calcular porcentaje de cumplimiento | M5 | CP-10, CP-F01…F13 | Fórmula, exclusión NA y validaciones correctas | Sebastián + Erick | Tabla de entradas/salidas y cálculo observado | Pendiente |
| RF-11 | Asignar estado de cumplimiento | M5 | CP-11, CP-F01…F10 | Estado coincide con límites acordados | Sebastián + Erick | Resultado por cada límite | Pendiente |
| RF-12 | Generar reporte | M6 | CP-12 | Reporte coincide con datos de evaluación | Erick + Sebastián | Archivo de reporte ficticio | Pendiente |
| RF-13 | Controlar permisos | M7 | CP-13 | Acciones y datos limitados por rol | Jonathan + Sebastián | Matriz rol/acción y resultado negativo | Pendiente |
| RF-14 | Persistir datos de evaluación | M4 | CP-05, CP-14 | Respuestas/evidencias sobreviven recarga | Carlos + Sebastián | Evidencia antes/después | Pendiente |
| RF-15 | Buscar/consultar biblioteca | M1 | CP-15 | Búsqueda pertinente y acceso a ficha | Jonathan + Sebastián | Captura de consulta y resultado | Pendiente |
| RNF-01 | Validación e integridad de entradas (asociación provisional) | M4 | CP-06, CP-F13 | Entradas inválidas rechazadas sin corrupción | Sebastián + desarrollador | Registro de pruebas negativas | Pendiente |
| RNF-02 | Persistencia y consistencia (asociación provisional) | M4 | CP-01, CP-05, CP-14 | Datos conservados y relaciones consistentes | Carlos + Sebastián | Evidencia de reconsulta | Pendiente |
| RNF-03 | Manejo controlado de evidencias (asociación provisional) | M4 | CP-07 | Evidencias permitidas asociadas y accesibles según permiso | Sebastián + Jonathan | Archivo de prueba no sensible y resultado | Pendiente |
| RNF-04 | Seguridad y autorización (asociación provisional) | M7 | CP-13 | Operaciones no autorizadas denegadas | Jonathan + Sebastián | Resultado de pruebas negativas | Pendiente |
| RNF-05 | Consistencia de reportes/documentación (asociación provisional) | M6 / transversal | CP-12, CA-13 | Reporte/documentación fiel, trazable y legible | Erick + Sebastián | Reporte y checklist documental | Pendiente |
| RNF-06 | Usabilidad (asociación provisional) | M1–M5 | CA-11 | Tareas prioritarias realizables; hallazgos anotados | Sebastián + Jonathan | Protocolo y observaciones anonimizadas | Pendiente |
| RNF-07 | Instalación reproducible (asociación provisional) | Transversal | CA-12 | Instalación limpia conforme a instrucciones | Carlos + Sebastián | Pasos y registro del entorno | Pendiente |

## Actualización durante los sprints

En cada ejecución añadir versión/commit, fecha, ambiente, estado (Aprobado,
Fallido, Bloqueado o No aplica justificado), enlace a defecto y evidencia. Al
confirmarse el catálogo oficial, reemplazar las asociaciones provisionales,
conservar historial de cambios y revisar que cada requisito tenga caso y criterio
observable. Requisitos sin cobertura deben quedar visibles como brecha de pruebas.
