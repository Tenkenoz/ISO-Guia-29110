# Plan de pruebas — ISO-Guía 29110

## 1. Información general

| Campo | Valor |
|---|---|
| Proyecto | ISO-Guía 29110 |
| Institución | Escuela Superior Politécnica del Ejército (ESPE) |
| Asignatura | Aseguramiento de la Calidad del Software |
| Grupo | Grupo 1, según EDT-01 |
| Integrantes | Erick Obando, Jonathan Jaguaco, Carlos Caiza y Sebastián Lasso |
| Responsable | Sebastián Lasso — QA, evaluaciones y pruebas |
| Versión | 1.0 — línea base inicial para Sprint 1 |
| Fecha | 29 de noviembre de 2026 |

Este plan establece el enfoque, los casos iniciales, la aceptación y la trazabilidad
para verificar ISO-Guía 29110 durante los tres sprints. Es un artefacto de
planificación: no constituye evidencia de que exista o haya sido probada una
implementación funcional.

## 2. Objetivo de las pruebas

Comprobar, con resultados reproducibles y evidencia, que el sistema satisface los
requisitos funcionales y no funcionales acordados: consulta de la familia ISO/IEC
29110, gestión de evaluaciones y respuestas C/P/NC/NA, registro de evidencia,
cálculo y presentación del cumplimiento, identificación de brechas, permisos,
persistencia y reportes. Las verificaciones también deben detectar errores de
contenido, acceso indebido, pérdida de datos y barreras relevantes de uso.

## 3. Alcance

Se planifican pruebas sobre todos los módulos. M1–M5 son núcleo obligatorio para
aprobar; M6–M7 son ampliaciones previstas para máxima calificación. Que un módulo
esté en alcance no significa que se encuentre implementado.

| Módulo | Función considerada | Prioridad de producto | Cobertura prevista |
|---|---|---|---|
| M1 Biblioteca | Navegación, agrupación y búsqueda de normas | Obligatorio | Funcional, interfaz, contenido y enlaces |
| M2 Fichas | Datos, propósito, audiencia, relaciones y fuente | Obligatorio | Funcional, contenido y enlaces |
| M3 Acceso oficial | Acceso a fuentes oficiales verificables | Obligatorio | Enlaces, disponibilidad y derechos de acceso |
| M4 Checklist | Organización, evaluación, preguntas, respuestas, observaciones y evidencias | Obligatorio | Flujo, validación, integración, seguridad y persistencia |
| M5 Tablero | Métricas, estados, brechas y acciones | Obligatorio | Cálculo, límites, integración y usabilidad |
| M6 Reportes | Consulta/exportación de resultados | Complementario | Contenido, permisos, formato e integración |
| M7 Administración | Gestión de contenido, usuarios y roles | Complementario | Permisos, seguridad, auditoría e interfaz |

Se excluyen la redistribución de normas protegidas y el uso de datos personales o
evidencias reales no autorizadas. Los datos de prueba serán ficticios.

## 4. Estrategia general

La estrategia será incremental durante Sprint 1–3: preparar requisitos y casos en
Sprint 1; ajustar casos y probar componentes e integraciones a medida que se
implementen en Sprint 2; ejecutar flujos de sistema, aceptación, regresión e
instalación sobre una versión integrada en Sprint 3. En cada cambio se seguirá la
trazabilidad requisito → caso → ejecución → defecto (si aplica) → evidencia.

Los casos se priorizan por criticidad del flujo obligatorio, impacto en datos y
riesgo. Se revisarán requisitos y criterios antes de ejecutar; se registrarán
precondiciones, datos, pasos, resultado observado, estado, responsable y evidencia.
Un fallo reproducible se documenta en `REGISTRO-DE-DEFECTOS.md`, se corrige mediante
el flujo de ramas/PR del repositorio y se verifica con repetición y regresión.
Contenido normativo se revisará contra fuentes oficiales, edición identificada,
paráfrasis propia y acceso permitido.

### 4.1 Tipos de pruebas planificados

| Tipo | Objetivo y qué se evaluará | Cómo se realizará | Responsable principal | Resultado esperado |
|---|---|---|---|---|
| Unitarias | Reglas aisladas: validaciones, fórmula, redondeo y estados | Casos deterministas con entradas y salidas conocidas; herramienta pendiente | Desarrollador del componente y Sebastián para revisión QA | Cada regla produce el resultado especificado; límites cubiertos |
| Integración | Interacción entre organización, evaluación, checklist, respuestas, evidencias y tablero | Recorridos de datos entre componentes y revisión de persistencia | Sebastián con responsables de módulos | Datos y estados coherentes a lo largo del flujo |
| API | Contratos, validación de entrada, códigos y autorización, si existe API | Solicitudes válidas, inválidas y sin permisos contra endpoints disponibles | Responsable backend por definir y Sebastián | Contrato consistente; rechazo seguro de entradas y accesos no autorizados |
| Interfaz | Controles, navegación, mensajes y visualización | Casos manuales por navegador y resolución/punto de vista definidos al acordar entorno | Jonathan y Sebastián | Controles comprensibles, errores visibles y datos correctos |
| Sistema | Comportamiento del producto integrado de extremo a extremo | Flujos de organización a tablero/reporte en instalación de prueba | Sebastián con equipo | Requisitos de sistema demostrables sin defectos bloqueantes |
| Usabilidad | Comprensión y realización de tareas principales | Sesiones guiadas con participantes del equipo/usuarios académicos; protocolo por acordar | Sebastián; apoyo de Jonathan | Tareas completadas, fricciones y observaciones registradas |
| Seguridad | Autorización, aislamiento de datos, validación y exposición de secretos | Revisión de permisos y pruebas negativas autorizadas; configuración pendiente | Jonathan y Sebastián | Solo acciones permitidas; datos protegidos y sin secretos en repositorio |
| Rendimiento | Tiempos y estabilidad en cargas acordadas | Medición sobre conjunto de datos y umbrales definidos por el equipo | Erick y Sebastián | Umbrales acordados satisfechos; umbrales aún pendientes |
| Instalación | Reproducibilidad del despliegue | Instalación limpia siguiendo instrucciones aprobadas | Carlos y Sebastián | Aplicación inicia con configuración documentada, sin pasos implícitos |
| Aceptación | Adecuación a criterios del proyecto | Demostración de escenarios y revisión de matriz de aceptación | Equipo y docente/representante académico | Criterios demostrados y pendientes explícitos; aprobación registrada por quien corresponda |

Todas las categorías anteriores están **planificadas**. Ninguna se declara
ejecutada en esta versión. La pila base está confirmada (React + Spring Boot +
PostgreSQL + JWT + Docker Compose, Sprint 1 #36); la herramienta de pruebas,
navegador soportado, infraestructura y límites de rendimiento siguen pendientes
de decisión técnica.

## 5. Criterios de entrada y salida

**Entrada:** requisito y criterio de aceptación revisados; funcionalidad disponible
en entorno identificable; versión/contribuciones registrado; datos de prueba preparados;
precondiciones satisfechas; resultado esperado verificable; responsable y evidencia
definidos. Si falta una condición, el caso queda bloqueado/no ejecutable y se
registra la causa, sin marcarlo como aprobado.

**Salida de una ejecución:** todos los casos del alcance tienen resultado (aprobado,
fallido, bloqueado o no aplicable con justificación); fallos tienen defecto
relacionado; evidencias y versión están registradas; regresiones afectadas fueron
repetidas.

**Aprobación de una entrega:** criterios obligatorios de aceptación demostrados;
ningún defecto crítico o alto abierto que impida el uso seguro del alcance
obligatorio; defectos restantes aceptados explícitamente por el equipo/docente con
impacto documentado; instalación y documentación necesarias disponibles. Los
criterios no ejecutados no se consideran aprobados.

## 6. Ambiente de pruebas

| Elemento | Situación inicial |
|---|---|
| Navegador y versiones | Pendiente de selección y registro por el equipo |
| Entorno de ejecución y sistema operativo | Pila confirmada: React + Spring Boot + PostgreSQL + JWT + Docker Compose; sin aplicación implementada en el repositorio al cierre del Sprint 1 |
| Base de datos | PostgreSQL confirmado (Sprint 1, #36); esquema y migraciones aún no implementados |
| Datos | Datos ficticios y controlados: organizaciones, normas y respuestas de prueba; sin datos personales ni copias protegidas |
| Herramientas de pruebas/API | Pendientes de selección; la API se implementará con Spring Boot |
| Configuración | Documentar versión, contribuciones, variables de ejemplo no secretas, navegador y datos usados en cada ejecución |

La pila base está definida; antes de la primera ejecución técnica deben registrarse
navegador, herramientas de prueba, infraestructura y umbrales.

## 7. Responsabilidades

| Integrante | Responsabilidad relacionada con calidad |
|---|---|
| Erick Obando | Liderazgo, planificación, métricas, tablero e integración; colaboración en fórmula y umbrales de rendimiento |
| Jonathan Jaguaco | Arquitectura frontend, biblioteca, navegación y seguridad; pruebas de interfaz y permisos de su alcance |
| Carlos Caiza | Requisitos, modelo de datos, fichas y contenido; mantener el catálogo RF/RNF de REQ-01 y apoyar pruebas de contenido/persistencia |
| Sebastián Lasso | Evaluaciones, checklist, respuestas, evidencias, brechas, QA, pruebas, defectos y documentación de usuario |

Cada desarrollador prepara/verifica su cambio; Sebastián coordina casos, evidencia,
integración y aceptación. La aprobación académica y las decisiones de equipo solo
se registran cuando ocurran.

## 8. Casos iniciales de prueba

Los casos tienen estado inicial **Pendiente de implementación**. Los IDs RF/RNF y
sus significados se toman del catálogo canónico de
[`REQ-01`](../evidencias-iso29110/REQ-01-requisitos-y-modelo-datos.md)
(secciones 3 y 4); la correspondencia con casos se mantiene en
[`MATRIZ-DE-TRAZABILIDAD-PRUEBAS.md`](MATRIZ-DE-TRAZABILIDAD-PRUEBAS.md).

| Código | Nombre | Requisito | Objetivo | Precondiciones y datos | Pasos | Resultado esperado | Prioridad | Responsable | Estado inicial |
|---|---|---|---|---|---|---|---|---|---|
| CP-01 | Registrar organización | RF-05, RNF-02 | Crear organización con datos válidos | Usuario con permiso; datos ficticios completos | Abrir registro, ingresar datos, guardar y volver a consultar | Registro creado una vez y disponible tras recarga | Alta | Sebastián + responsable de módulo | Pendiente de implementación |
| CP-02 | Seleccionar norma | RF-01, RF-02, RF-04 | Asociar una norma disponible a evaluación | Organización existente; catálogo con ficha y fuente | Abrir catálogo, consultar ficha, comprobar acceso oficial y seleccionar norma | Se selecciona norma correcta y se conserva su referencia | Alta | Sebastián + Carlos | Pendiente de implementación |
| CP-03 | Iniciar evaluación | RF-06 | Crear evaluación para organización/norma | Organización y norma existentes; permiso válido | Iniciar evaluación y abrirla | Evaluación identificable, vinculada y con checklist disponible | Alta | Sebastián | Pendiente de implementación |
| CP-04 | Visualizar checklist | RF-06 | Comprobar lista y metadatos | Evaluación creada y checklist disponible | Abrir evaluación y recorrer ítems | Ítems completos, identificables y asociados a la norma | Alta | Sebastián + Carlos | Pendiente de implementación |
| CP-05 | Registrar respuesta | RF-07, RNF-02 | Guardar respuesta permitida | Evaluación abierta; ítem aplicable | Elegir C, guardar, salir y volver | Respuesta se conserva en el ítem correcto | Alta | Sebastián | Pendiente de implementación |
| CP-06 | Validar valores C/P/NC/NA | RF-07 | Aceptar solo estados definidos | Evaluación abierta | Probar cada valor permitido y un valor inválido por interfaz/servicio | C/P/NC/NA aceptados; valor inválido rechazado con mensaje y sin alterar datos | Alta | Sebastián + Jonathan | Pendiente de implementación |
| CP-07 | Adjuntar evidencia | RF-08, RNF-03 | Asociar referencia/archivo de evidencia | Evaluación e ítem existentes; formato permitido por definir | Adjuntar evidencia válida, guardar, reabrir; intentar archivo no permitido | Evidencia válida queda ligada al ítem; inválida se rechaza sin pérdida | Alta | Sebastián + responsable backend | Pendiente de implementación |
| CP-08 | Registrar observación | RF-08 | Guardar nota contextual | Evaluación e ítem existentes | Ingresar observación, guardar y consultar | Texto se asocia al ítem correcto y persiste | Media | Sebastián | Pendiente de implementación |
| CP-09 | Identificar brechas | RF-12 | Mostrar ítems no conformes/parciales | Respuestas NC y P guardadas | Abrir tablero/detalle de brechas | Se listan los ítems con brecha y referencia para acción | Alta | Sebastián + Erick | Pendiente de implementación |
| CP-10 | Calcular cumplimiento | RF-09 | Verificar fórmula y reglas de cálculo | Conjuntos de respuesta de CP-F01…F13 | Calcular y comparar numerador, denominador, porcentaje y estado | Coincide con valores de la sección 9; NA queda excluido | Alta | Sebastián + Erick | Pendiente de implementación |
| CP-11 | Asignar estados | RF-10 | Comprobar límites y rótulos | Porcentajes de prueba 0, 39, 40, 79, 80, 99 y 100 | Evaluar cada límite | Estado coincide exactamente con la tabla de REQ-01 | Alta | Sebastián + Erick | Pendiente de implementación |
| CP-12 | Generar reporte | RF-13 | Presentar resultado trazable | Evaluación con datos; M6 disponible | Solicitar y abrir reporte | Reporte coincide con evaluación y respeta formato acordado | Media | Sebastián + Erick | Pendiente de implementación |
| CP-13 | Controlar permisos | RF-15, RNF-03 | Impedir acción no autorizada | Usuarios ficticios con roles distintos; roles definidos | Ejecutar lectura/escritura permitida y denegada | Solo rol autorizado accede; denegación no revela datos de otro ámbito | Alta | Sebastián + Jonathan | Pendiente de implementación |
| CP-14 | Persistencia de datos | RNF-02, RF-07, RF-08 | Comprobar conservación tras cierre/recarga | Datos ficticios creados en evaluación | Guardar respuesta y evidencia; recargar o iniciar sesión nuevamente | Datos conservados sin duplicación ni asociación incorrecta | Alta | Sebastián + Carlos | Pendiente de implementación |
| CP-15 | Consultar biblioteca, mapa y ficha | RF-01, RF-02, RF-03, RF-04 | Verificar búsqueda, mapa y contenido atribuible | Catálogo con fichas y fuentes aprobadas | Buscar norma, recorrer el mapa, abrir ficha y fuente oficial | Resultado pertinente; cada nodo del mapa abre una ficha existente; ficha incluye fuente/edición y enlace verificable | Media | Sebastián + Carlos | Pendiente de implementación |
| CP-16 | Historial, cierre, reapertura y comparación | RF-14, RNF-02 | Conservar resultados cerrados y comparar avance | Dos evaluaciones ficticias de la misma organización y norma; usuarios de los tres roles | Responder todo y finalizar; cambiar el checklist; consultar historial por organización, norma y fecha de inicio, con paginación; reabrir con motivo, corregir y volver a finalizar; comparar ambas evaluaciones; repetir como consultor y como evaluador ajeno | La finalizada conserva su porcentaje/estado y su desglose por apartado aunque cambie el checklist; no admite cambios hasta reabrirse; la reapertura guarda motivo, responsable y resultado anterior; la comparación muestra diferencia de porcentaje y de estado; fechas en hora de Ecuador; el evaluador ajeno recibe 403 | Alta | Carlos + Sebastián | Ejecutado en navegador real con datos sintéticos ([`historial-ui.json`](evidence/s3-carlos/historial-ui.json), 28/28); pendiente la validación final (#17) |

### Registro de ejecución

Al ejecutar, añadir a cada caso: fecha/hora, ambiente, versión/contribuciones, resultado
observado, estado, ejecutor, enlace a defecto y ubicación de evidencia. No se
reemplaza el estado inicial hasta tener una ejecución documentada.

## 9. Casos de prueba de la fórmula de cumplimiento

Fórmula del proyecto: **Cumplimiento (%) = [(C + 0.5 × P) / (T − NA)] × 100**,
donde C son ítems cumplidos, P parcialmente cumplidos, T total de ítems y NA no
aplicables. Para obtener resultados reproducibles, NC aporta cero al numerador;
las respuestas C/P/NC forman los ítems aplicables evaluados. Los estados son: 0 %
sin ítems evaluados = No iniciado; 1–39 = En inicio; 40–79 = En progreso; 80–99 =
Casi conforme; 100 = Conforme.

| Código | Entrada (C,P,NC,NA; T) | Cálculo esperado | Estado esperado |
|---|---|---|---|
| CP-F01 | (0,0,0,0; 0), ninguna respuesta | 0 %, caso sin ítems evaluados | No iniciado |
| CP-F02 | (0,1,0,0; 1) | (0+0.5)/1×100 = 50 % | En progreso |
| CP-F03 | (1,0,0,1; 2) | 1/1×100 = 100 % | Conforme |
| CP-F04 | (39,0,61,0; 100) | 39/100×100 = 39 % | En inicio |
| CP-F05 | (40,0,60,0; 100) | 40/100×100 = 40 % | En progreso |
| CP-F06 | (79,0,21,0; 100) | 79/100×100 = 79 % | En progreso |
| CP-F07 | (80,0,20,0; 100) | 80/100×100 = 80 % | Casi conforme |
| CP-F08 | (99,0,1,0; 100) | 99/100×100 = 99 % | Casi conforme |
| CP-F09 | (8,0,0,0; 8) | 8/8×100 = 100 % | Conforme |
| CP-F10 | (0,0,0,4; 4) | Denominador 0: no se evalúa la fórmula | Sin ítems aplicables; sin porcentaje; excluido de los promedios del tablero |
| CP-F11 | (1,0,1,1; 3) | 1/(3−1)×100 = 50 % | En progreso; confirma exclusión NA |
| CP-F12 | (1,1,0,0; 2) | 1.5/2×100 = 75 % antes de redondeo | En progreso; confirmar presentación de decimales |
| CP-F13 | Conteos negativos, fraccionarios, no numéricos, NA>T o C+P+NC+NA≠T | Entrada inválida, sin cálculo ni persistencia parcial | Error de validación definido y registrado; regla técnica pendiente |

El caso de todos-NA exige evitar la división por cero. La regla está confirmada en
REQ-01 (RN-04 y D-03) y en la decisión del Sprint 1 (issue #36): cuando
`T - NA = 0`, el estado es **Sin ítems aplicables**, no se asigna porcentaje y la
evaluación se excluye de los promedios del tablero. No se asume que el redondeo sea
entero: guardar la precisión de cálculo y acordar el formato de presentación antes
de la ejecución. Validar que repetir el mismo conjunto produce el mismo resultado y
que cambiar un único estado cambia el resultado de forma coherente.

## 10. Plan de aceptación

La aceptación se realizará sobre una versión integrada instalable, con recorrido
demostrable y datos ficticios. El equipo revisará la matriz siguiente; el docente o
representante académico confirmará aceptación cuando corresponda. Todos los estados
permanecen **Pendiente** hasta contar con evidencia real.

| ID | Criterio | Requisito | Método de verificación | Resultado esperado | Estado |
|---|---|---|---|---|---|
| CA-01 | Requisitos funcionales de alcance cubiertos | RF-01–RF-15 | Revisar trazabilidad y ejecutar casos aplicables | Funciones requeridas demostradas o excepción acordada | Pendiente |
| CA-02 | Requisitos no funcionales verificados | RNF-01–RNF-07 | Ejecución/revisión según criterio medible acordado | Evidencia por RNF; objetivos aprobados | Pendiente |
| CA-03 | Checklist muestra ítems completos y permite responder C/P/NC/NA | RF-06, RF-07 | CP-04, CP-06 y recorrido guiado | Respuestas válidas asociadas al ítem correcto | Pendiente |
| CA-04 | Respuestas persisten | RF-07, RNF-02 | CP-05, CP-14 | Reapertura mantiene valores sin duplicación | Pendiente |
| CA-05 | Evidencias se registran y consultan | RF-08, RNF-03 | CP-07; comprobar asociación y acceso | Evidencia autorizada asociada a respuesta | Pendiente |
| CA-06 | Porcentaje correcto, incluidos límites y NA | RF-09 | CP-10 y CP-F01–F13 | Coincide con el cálculo esperado, incluida la regla Sin ítems aplicables | Pendiente |
| CA-07 | Estado automático correcto | RF-10 | CP-11 y CP-F01–F10 | Etiquetas coinciden en todos los límites | Pendiente |
| CA-08 | Brechas identificables | RF-12 | CP-09 | Ítems con P/NC visibles y accionables | Pendiente |
| CA-09 | Reportes fieles a evaluación | RF-13 | CP-12 y comparación con fuente | Contenido consistente y formato aprobado | Pendiente; módulo complementario |
| CA-10 | Permisos protegen operaciones/datos | RF-15, RNF-03 | CP-13, revisión de seguridad | Lecturas y escrituras limitadas a permisos | Pendiente |
| CA-11 | Uso comprensible | RNF-01 | Pruebas de tareas con participantes y registro de fricciones | Tareas prioritarias completables; hallazgos resueltos/aceptados | Pendiente |
| CA-12 | Instalación reproducible | RNF-06 | Instalación limpia en entorno acordado | Aplicación inicia siguiendo documentación | Pendiente |
| CA-13 | Documentación suficiente y contenido trazable | RNF-05, RF-01, RF-02, RF-04 | Revisión de manuales, fuentes, versiones y enlaces | Instrucciones claras y referencias verificables | Pendiente |

La aceptación no se declara mientras haya criterios sin ejecutar, defectos críticos
abiertos, reglas de negocio pendientes que afecten resultados o evidencia incompleta.

## 11. Defectos, evidencia y regresión

Registrar defectos en [`REGISTRO-DE-DEFECTOS.md`](REGISTRO-DE-DEFECTOS.md). Cada
ejecución debe identificar la versión (contribuciones), ambiente, caso, datos ficticios y
evidencia sin secretos ni documentos ISO protegidos. Después de una corrección se
repite el caso fallido y los casos relacionados; anotar contribuciones de corrección y
resultado de regresión.

## 12. Trazabilidad

La matriz de requisitos → casos → módulos → resultado esperado → evidencia se
mantiene en [`MATRIZ-DE-TRAZABILIDAD-PRUEBAS.md`](MATRIZ-DE-TRAZABILIDAD-PRUEBAS.md).
Los significados de RF-01…RF-15 y RNF-01…RNF-07 se toman del catálogo canónico de
[`REQ-01`](../evidencias-iso29110/REQ-01-requisitos-y-modelo-datos.md)
(secciones 3 y 4). Si el catálogo cambia, deben actualizarse la matriz, los casos y
la trazabilidad de forma conjunta; los requisitos sin caso específico quedan
visibles como brecha de pruebas.

## 13. Aporte al acta de inicio

**Sebastián Lasso — QA, evaluaciones y pruebas.** Asumo la preparación y mantenimiento
de casos de prueba, la revisión del flujo de evaluación y checklist, el control de
respuestas, observaciones y evidencias, la verificación de fórmula/estados, el
registro y seguimiento de defectos, la participación en pruebas de integración,
sistema, usabilidad y aceptación, y la documentación de usuario. Me comprometo a
trabajar con ramas e issues acordadas, mantener trazabilidad, registrar resultados
reproducibles y no declarar aprobaciones sin evidencia. Los acuerdos de trabajo
aplicables son los de PP-01: cambios enfocados, revisión cruzada por PR a `develop`,
documentación/evidencia asociadas y protección de secretos, datos personales y
material ISO protegido. Este texto es una propuesta de participación; no contiene
firma, aprobación ni aceptación fechada. Coordinar su incorporación con Erick en el
acta compartida, cuando exista, sin editar el aporte de otros integrantes.
