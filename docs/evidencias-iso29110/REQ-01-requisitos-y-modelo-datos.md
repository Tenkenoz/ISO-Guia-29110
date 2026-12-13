# REQ-01 Especificación de requisitos y modelo de datos — ISO-Guía 29110

| Campo | Detalle |
|---|---|
| Código | REQ-01 |
| Producto | Especificación de requisitos de software |
| Proyecto | ISO-Guía 29110 (Grupo 1) |
| Autor | Carlos Caiza |
| Revisor | Jonathan Jaguaco |
| Aprobación | Erick Obando |
| Sprint | 1 — Inicio y base del proyecto |
| Rama | `docs/carlos-requisitos-modelo` |
| Issue | [#4 — docs(requirements): especificar requisitos y modelo de datos](https://github.com/Tenkenoz/ISO-Guia-29110/issues/4) |
| Fecha | 30 de noviembre de 2026 |
| Estado | Línea base integrada; validación académica pendiente. |
| Nota de entrega | Integrado en `develop` mediante PR #34; las futuras revisiones deben conservar la trazabilidad con la matriz de pruebas. |

## Contenido

1. [Objetivo y alcance](#1-objetivo-y-alcance)
2. [Actores y permisos](#2-actores-y-permisos)
3. [Requisitos funcionales](#3-requisitos-funcionales)
4. [Requisitos no funcionales](#4-requisitos-no-funcionales)
5. [Reglas de negocio y cálculo](#5-reglas-de-negocio-y-cálculo)
6. [Modelo de datos](#6-modelo-de-datos)
7. [Matriz de trazabilidad REQ → módulo → issue](#7-matriz-de-trazabilidad-req--módulo--issue)
8. [Criterios de aceptación del documento](#8-criterios-de-aceptación-del-documento)
9. [Decisiones y asuntos abiertos](#9-decisiones-y-asuntos-abiertos)
10. [Referencias](#10-referencias)

---

## 1. Objetivo y alcance

### 1.1 Objetivo

Definir de forma verificable y trazable los requisitos funcionales y no funcionales de ISO-Guía 29110 y el modelo de datos que los soporta, de manera que los módulos M1 a M7 puedan implementarse y probarse sin ambigüedad y que cada requisito tenga un criterio de aceptación comprobable.

Este documento es la fuente para el diseño detallado, las migraciones de base de datos y la matriz de pruebas del proyecto.

### 1.2 Alcance

El sistema es una aplicación web que funciona como biblioteca digital de la familia ISO/IEC 29110 y como herramienta de autoevaluación organizacional. Incluye:

- **M1 Biblioteca y M2 Fichas:** catálogo navegable de las partes de la familia, con ficha por parte.
- **M3 Acceso al documento:** enlace a la fuente oficial con indicación del tipo de acceso.
- **M4 Lista de verificación:** respuestas C/P/NC/NA, evidencias, observaciones y responsables.
- **M5 Tablero de estado:** cálculo de cumplimiento, estado automático, gráficos y brechas.
- **M6 Reportes:** exportación a PDF y XLSX.
- **M7 Administración:** gestión de contenido y usuarios con roles.

El catálogo mínimo que debe contener el sistema son las partes de la familia enumeradas en la Tabla 6 de la guía de la asignatura. Para agruparlas según RF-01 se aplica la siguiente clasificación, definida con la carga inicial del catálogo ([#11](https://github.com/Tenkenoz/ISO-Guia-29110/issues/11)) y coherente con los bloques de contenido del plan:

| Grupo (RF-01) | Partes |
|---|---|
| Visión general | 29110-1-1, 29110-1-2 |
| Perfiles | 29110-2-1, 29110-4-1 |
| Evaluación y certificación | 29110-3-1, 29110-3-2 |
| Guías | 29110-5-1-1, 29110-5-1-2, 29110-5-1-3, 29110-5-1-4, 29110-5-3, 29110-5-4, 29110-5-6-1, 29110-5-6-2 |

### 1.3 Fuera de alcance

- Certificación, auditoría o dictamen formal: los estados de aplicación son una convención académica de la actividad.
- Almacenamiento o redistribución de documentos ISO/IEC de pago. Solo se enlaza a la fuente oficial o a la copia institucional autorizada.
- Gestión multiinquilino, notificaciones, integraciones con sistemas externos y aplicaciones móviles nativas.
- Datos personales reales en los datos iniciales o de demostración.

### 1.4 Fuentes

| Fuente | Uso en este documento |
|---|---|
| Guía de actividad práctica, proyecto final parcial 2 (ESPE, 2026), secciones 4.3 a 4.7 y 6 | Requisitos funcionales, no funcionales, fórmula, estados, entidades mínimas y reglas de derechos de autor |
| Plan integral de desarrollo del proyecto ISO-Guía 29110, v1.0 (Grupo 1, 2026), secciones 3, 4, 10 y 11 | Prioridades, responsables, entidades propuestas, casos de prueba y reglas de contenido |
| ARQ-01 Arquitectura inicial (Jaguaco, 2026) | Capas, módulos, roles y ubicación del cálculo en el backend |

La redacción de las fichas y de este documento es propia; no reproduce texto de las normas.

## 2. Actores y permisos

| Acción | Administrador | Evaluador | Consultor |
|---|---|---|---|
| Consultar biblioteca, fichas y documentos oficiales | Sí | Sí | Sí |
| Registrar y editar organizaciones o proyectos | Sí | Sí | No |
| Crear evaluaciones y responder ítems | Sí | Sí | No |
| Adjuntar evidencias y registrar acciones de mejora | Sí | Sí | No |
| Consultar tablero y exportar reportes | Sí | Sí | Solo consulta |
| Administrar normas, apartados e ítems | Sí | No | No |
| Administrar usuarios y roles | Sí | No | No |
| Cerrar o reabrir evaluaciones | Sí | Sí (propias) | No |

Las restricciones de esta tabla se validan en el servidor en cada petición (RNF-03); la interfaz solo oculta opciones y no decide permisos.

## 3. Requisitos funcionales

### 3.1 Convenciones

- La numeración `RF-01` a `RF-15` se mantiene igual a la guía para conservar la trazabilidad.
- **Prioridad** reproduce la prioridad de la guía: Alta (indispensable) o Media (complementaria).
- El **criterio de aceptación** debe poder comprobarse con una prueba manual o automatizada y se usa como base de los casos de prueba.

### 3.2 Requisitos

| Código | Módulo | Requisito | Prioridad | Criterio de aceptación verificable | Dueño |
|---|---|---|---|---|---|
| RF-01 | M1 | Listar las partes de la familia agrupadas por tipo de documento. | Alta | La biblioteca muestra todas las partes de la Tabla 6 de la guía, sin faltantes, agrupadas en los cuatro grupos definidos en 1.2. | Jonathan |
| RF-02 | M2 | Mostrar por cada parte una introducción redactada con paráfrasis propia y con las fuentes consultadas. | Alta | Cada ficha presenta propósito, audiencia, contenido principal, fuentes citadas y enlaces; la revisión por muestreo no encuentra texto copiado. | Carlos |
| RF-03 | M1 | Mostrar un mapa gráfico de la familia que permita navegar a la ficha de cada parte. | Media | Cada nodo del mapa abre una ficha existente y no hay enlaces rotos. | Jonathan |
| RF-04 | M3 | Incluir en cada ficha un botón para consultar el documento oficial con el tipo de acceso indicado. | Alta | Todas las partes tienen botón y etiqueta de acceso (Gratuito, De pago, Institucional o Verificar); el registro de verificación de enlaces está completo. | Carlos |
| RF-05 | M5 | Registrar organizaciones o proyectos a evaluar con nombre, número de personas y perfil objetivo. | Alta | Se puede crear, editar, listar y consultar una organización; nombre obligatorio, número de personas entero positivo y perfil dentro del catálogo. | Erick |
| RF-06 | M4 | Presentar la lista de verificación de cada parte, organizada por proceso, actividad y tarea cuando corresponda. | Alta | La lista del Perfil Básico está completa y cada parte restante tiene al menos cinco ítems; la jerarquía proceso → apartado → ítem se conserva. | Sebastián |
| RF-07 | M4 | Permitir marcar cada ítem como Cumple, Cumple parcialmente, No cumple o No aplica. | Alta | Cada ítem guarda exactamente uno de los cuatro valores y lo recupera al reabrir la evaluación; no existen dos respuestas vigentes para el mismo ítem. | Sebastián |
| RF-08 | M4 | Adjuntar evidencias por ítem (archivo o enlace) y registrar observación, responsable y fecha. | Media | Cada respuesta admite cero o más evidencias; el tipo archivo guarda la ruta controlada, el tipo enlace valida una URL y se registran descripción, responsable y fecha. | Sebastián |
| RF-09 | M5 | Calcular automáticamente el porcentaje de cumplimiento por norma, por proceso y por organización. | Alta | El resultado coincide con los casos de prueba de la sección 5.5 en todos los niveles y se recalcula al modificar una respuesta. | Erick |
| RF-10 | M5 | Asignar el estado de aplicación de cada norma según la tabla de estados. | Alta | Cada porcentaje produce el estado correspondiente; los valores 0, 39, 40, 79, 80, 99 y 100 % caen en el estado esperado. | Erick |
| RF-11 | M5 | Mostrar un tablero con indicadores y gráficos del avance de cada norma. | Alta | El tablero muestra porcentaje, estado y desagregado C/P/NC/NA por organización y norma; los filtros actualizan gráficos e indicadores. | Erick |
| RF-12 | M5 | Listar las brechas (ítems NC y P) con su acción de mejora. | Media | La lista coincide con las respuestas No cumple y Cumple parcialmente y permite registrar y consultar la acción de mejora. | Sebastián |
| RF-13 | M6 | Exportar reportes de estado a PDF y a hoja de cálculo. | Media | La exportación incluye organización, norma, fecha, responsable, porcentaje, estado y brechas, y abre sin errores en el programa de destino. | Erick |
| RF-14 | M5 | Guardar el historial de evaluaciones para comparar el avance en el tiempo. | Media | Dos evaluaciones de la misma organización y norma se comparan con su diferencia de porcentaje y de estado. | Carlos |
| RF-15 | M7 | Administrar normas, apartados, ítems y usuarios con control de acceso por rol. | Media | Solo el administrador modifica contenido o usuarios; evaluador y consultor reciben 403 en esas operaciones y todo cambio queda con marca de tiempo. | Jonathan |

## 4. Requisitos no funcionales

| Código | Atributo | Criterio de aceptación | Verificación | Responsable |
|---|---|---|---|---|
| RNF-01 | Usabilidad | Un usuario nuevo marca un ítem de la lista de verificación en menos de tres clics desde la ficha de la norma. | Prueba de tarea guiada con conteo de clics; se registra en el informe de pruebas. | Sebastián |
| RNF-02 | Persistencia | Las evaluaciones, respuestas y evidencias se conservan al cerrar y volver a abrir el sistema. | Reinicio del entorno y consulta de una evaluación existente. | Carlos |
| RNF-03 | Seguridad | Contraseñas almacenadas solo como hash; los roles limitan quién edita contenido y quién solo consulta. | Pruebas de autorización 401/403 e inspección de la tabla de usuarios. | Jonathan |
| RNF-04 | Rendimiento | La ficha de una norma y su lista de verificación cargan en menos de dos segundos en un equipo de laboratorio. | Medición con el catálogo inicial completo y la lista del Perfil Básico. | Erick |
| RNF-05 | Mantenibilidad | Código versionado en Git con README, instrucciones de instalación y documentación de los módulos principales. | Revisión documental y de repositorio en el cierre de sprint. | Todos |
| RNF-06 | Portabilidad | El sistema se instala y ejecuta siguiendo el manual técnico en un equipo distinto al de desarrollo. | Instalación limpia documentada con capturas. | Carlos |
| RNF-07 | Accesibilidad | Contraste legible, texto alternativo en imágenes y navegación básica con teclado. | Revisión con lista de comprobación de accesibilidad en las pantallas principales. | Jonathan |

## 5. Reglas de negocio y cálculo

### 5.1 Fórmula de cumplimiento (RN-01)

El cumplimiento de una norma excluye los ítems marcados como No aplica y asigna la mitad de valor a los que cumplen parcialmente:

$$\text{Cumplimiento}(\%) = \frac{C + 0{,}5 \times P}{T - NA} \times 100$$

donde `C` es el número de ítems que cumplen, `P` los que cumplen parcialmente, `T` el total de ítems de la norma y `NA` los que no aplican. El cálculo se ejecuta en el backend (servicio de cálculo) y no se duplica en la interfaz.

El mismo cálculo se aplica por proceso (apartado), considerando solo los ítems de ese apartado, y por norma. El indicador de una organización será la lista de indicadores de sus evaluaciones por norma; no se define un promedio ponderado entre normas distintas.

### 5.2 Estados de aplicación (RN-02)

| Cumplimiento | Estado |
|---|---|
| 0 % (sin ítems evaluados) | No iniciado |
| 1 % a 39 % | En inicio |
| 40 % a 79 % | En progreso |
| 80 % a 99 % | Casi conforme |
| 100 % | Conforme |

Los rangos son una convención académica de la actividad y no sustituyen un dictamen de certificación.

### 5.3 Precisión y redondeo (RN-03)

El sistema calcula el porcentaje sin redondear, lo muestra con un decimal y aplica los rangos de 5.2 sobre el valor exacto:

- `p = 0` → No iniciado
- `0 < p < 40` → En inicio
- `40 ≤ p < 80` → En progreso
- `80 ≤ p < 100` → Casi conforme
- `p = 100` → Conforme

Así se evita que un valor como 39,6 % se muestre como 40 % pero se clasifique como «En inicio» de forma inconsistente.

### 5.4 Control de ítems aplicables (RN-04)

Cuando todos los ítems de una norma están marcados como No aplica (`T - NA = 0`), la fórmula no se evalúa: el sistema no divide entre cero, no asigna porcentaje y marca la evaluación con el estado extendido **Sin ítems aplicables**. Ese estado se muestra en la ficha, no se cuenta como conformidad y se excluye de los promedios del tablero.

### 5.5 Casos de prueba obligatorios de la fórmula (RN-05)

| Caso | Entrada | Resultado esperado |
|---|---|---|
| Sin evaluación | Sin respuestas | 0 %, No iniciado |
| Parcial | C = 0, P = 1, T = 1, NA = 0 | 50 %, En progreso |
| No aplica | C = 1, P = 0, T = 2, NA = 1 | 100 %, Conforme |
| Límite inferior | Datos equivalentes a 39 % | En inicio |
| Límite medio | Datos equivalentes a 40 % | En progreso |
| Límite superior | Datos equivalentes a 80 % | Casi conforme |
| Completo | Todos los aplicables cumplen | 100 %, Conforme |
| Sin aplicables | T = NA | Sin ítems aplicables, sin porcentaje |

### 5.6 Otras reglas

| Código | Regla |
|---|---|
| RN-06 | Existe como máximo una respuesta vigente por ítem y evaluación; una nueva respuesta actualiza la existente y recalcula la evaluación. |
| RN-07 | Una evaluación pertenece a una única organización y a una única norma; varias evaluaciones de la misma pareja son válidas y constituyen el historial. |
| RN-08 | Al cerrar una evaluación se conservan el porcentaje y el estado calculados; una evaluación cerrada es de solo lectura hasta que un administrador o su evaluador la reabra indicando el motivo. La reapertura conserva el resultado anterior para auditoría (#15, V5). |
| RN-09 | Las evidencias son archivos o enlaces; no se aceptan copias de normas ISO de pago, datos personales ni secretos. Los tipos y tamaños permitidos se validan en el servidor. |
| RN-10 | El botón de acceso indica Gratuito, De pago, Institucional o Verificar; los enlaces se verifican antes de cada entrega y no se alojan copias no autorizadas. |
| RN-11 | Las normas, apartados e ítems se cargan como contenido configurable en la base; no se codifican en el frontend ni en el backend. |
| RN-12 | Todo permiso se valida en el servidor; la interfaz solo oculta acciones. |

## 6. Modelo de datos

### 6.1 Convenciones

- Modelo relacional normalizado (tercera forma) implementado en PostgreSQL, confirmado como parte de la decisión técnica del Sprint 1 (D-01, issue #36).
- Nombres de tablas y columnas en `snake_case`; llave primaria `id` con `BIGINT` autoincremental; llaves foráneas con sufijo `_id`.
- Marcas de tiempo `creado_en` y `actualizado_en` con zona horaria en todas las entidades editables.
- El contenido (normas, apartados, ítems) usa baja lógica con `activo` para no romper evaluaciones históricas.
- Los tipos se expresan en PostgreSQL; el modelo lógico se mantiene independiente del motor y cualquier cambio futuro requeriría una nueva decisión registrada.
- El diccionario físico (columnas, tipos, restricciones e índices) está en DIS-01; los nombres físicos coinciden con las entidades de esta sección.

### 6.2 Entidades

#### `familia`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `codigo` | VARCHAR(30) | No | Único. Ej.: ISO-IEC-29110 (agregado en V4, #15) |
| `nombre` | VARCHAR(120) | No | Único. Ej.: ISO/IEC 29110 |
| `descripcion` | TEXT | No | — |
| `creado_en`, `actualizado_en` | TIMESTAMPTZ | No | Valor por defecto `now()` |

#### `norma`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `familia_id` | BIGINT | No | FK → `familia(id)`, `ON DELETE RESTRICT` |
| `codigo` | VARCHAR(20) | No | Único. Ej.: 29110-5-1-2 |
| `titulo` | VARCHAR(200) | No | — |
| `edicion` | VARCHAR(40) | No | Ej.: 2011, 2018 + Amd 1:2025 |
| `tipo` | ENUM | No | `VISION_GENERAL`, `PERFIL`, `EVALUACION_CERTIFICACION`, `GUIA` |
| `audiencia` | TEXT | No | — |
| `proposito` | TEXT | No | Paráfrasis propia |
| `introduccion` | TEXT | No | Paráfrasis propia con fuentes |
| `enlace_oficial` | TEXT | No | URL `https` a la ficha o documento oficial |
| `tipo_acceso` | ENUM | No | `GRATUITO`, `PAGO`, `INSTITUCIONAL`, `VERIFICAR` |
| `contenido_resumen` | TEXT | Sí | Contenido principal, paráfrasis propia (V4, #15) |
| `fuente_cita` | TEXT | No | Cita APA 7 de la fuente oficial (V4, #15) |
| `estado_fuente` | ENUM | No | `VERIFICADO`, `PENDIENTE`, `NO_DISPONIBLE` (V4, #15) |
| `fuente_verificada_en` | TIMESTAMPTZ | Sí | Obligatoria si el estado no es `PENDIENTE` (V4, #15) |
| `activo` | BOOLEAN | No | Por defecto `true` |
| `creado_en`, `actualizado_en` | TIMESTAMPTZ | No | — |

#### `relacion_norma`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `norma_origen_id` | BIGINT | No | FK → `norma(id)`, `ON DELETE CASCADE` |
| `norma_destino_id` | BIGINT | No | FK → `norma(id)`, `ON DELETE CASCADE` |
| `tipo` | VARCHAR(40) | No | `COMPLEMENTA`, `SE_BASA_EN`, `GUIA_DE`, `AMPLIA`, `EVALUA`, `CERTIFICA` (catálogo cerrado en V4, #15) |
| `descripcion` | TEXT | Sí | Explicación de la relación para la ficha (V4, #15) |

Clave primaria compuesta (`norma_origen_id`, `norma_destino_id`); `CHECK (norma_origen_id <> norma_destino_id)`.

#### `apartado`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `norma_id` | BIGINT | No | FK → `norma(id)`, `ON DELETE CASCADE` |
| `codigo` | VARCHAR(20) | No | Ej.: GP.1, IS.2; único por norma |
| `nombre` | VARCHAR(200) | No | — |
| `orden` | INTEGER | No | Orden de presentación; único por norma |
| `activo` | BOOLEAN | No | Por defecto `true` |

#### `item_verificacion`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `apartado_id` | BIGINT | No | FK → `apartado(id)`, `ON DELETE CASCADE` |
| `codigo` | VARCHAR(30) | No | Ej.: GP.1.1; único por apartado |
| `enunciado` | TEXT | No | — |
| `producto_esperado` | TEXT | Sí | Evidencia esperada |
| `rol_responsable` | VARCHAR(20) | Sí | Ej.: GP, LT, CL, AN |
| `orden` | INTEGER | No | Único por apartado |
| `activo` | BOOLEAN | No | Por defecto `true` |

#### `usuario`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `nombre` | VARCHAR(120) | No | — |
| `correo` | VARCHAR(160) | No | Único, sin distinguir mayúsculas |
| `contrasena_hash` | TEXT | No | Hash con sal (nunca texto plano) |
| `rol` | ENUM | No | `ADMINISTRADOR`, `EVALUADOR`, `CONSULTOR` |
| `activo` | BOOLEAN | No | Por defecto `true` |
| `creado_en`, `actualizado_en` | TIMESTAMPTZ | No | — |

#### `organizacion`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `nombre` | VARCHAR(160) | No | — |
| `num_personas` | INTEGER | No | `CHECK (num_personas > 0)` |
| `perfil_objetivo` | ENUM | No | `ENTRADA`, `BASICO`, `INTERMEDIO`, `AVANZADO` |
| `activo` | BOOLEAN | No | Por defecto `true` |
| `creado_en`, `actualizado_en` | TIMESTAMPTZ | No | — |

#### `evaluacion`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `organizacion_id` | BIGINT | No | FK → `organizacion(id)`, `ON DELETE RESTRICT` |
| `norma_id` | BIGINT | No | FK → `norma(id)`, `ON DELETE RESTRICT` |
| `evaluador_id` | BIGINT | No | FK → `usuario(id)`, `ON DELETE RESTRICT` |
| `iniciada_en` | TIMESTAMPTZ | No | Por defecto `now()` |
| `cerrada_en` | TIMESTAMPTZ | Sí | Nulo mientras está abierta |
| `porcentaje` | NUMERIC(5,2) | Sí | `CHECK (porcentaje BETWEEN 0 AND 100)`; calculado |
| `estado` | ENUM | Sí | Calculado; incluye `SIN_APLICABLES` |
| `total_items`, `cumple`, `parcial`, `no_cumple`, `no_aplica` | INTEGER | Sí | Contadores calculados para reportes |
| `creado_en`, `actualizado_en` | TIMESTAMPTZ | No | — |

Índice por (`organizacion_id`, `norma_id`, `iniciada_en`). Los campos calculados son una instantánea que se recalcula en el servidor cuando cambia una respuesta.

#### `respuesta`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `evaluacion_id` | BIGINT | No | FK → `evaluacion(id)`, `ON DELETE CASCADE` |
| `item_id` | BIGINT | No | FK → `item_verificacion(id)`, `ON DELETE RESTRICT` |
| `valor` | ENUM | No | `C`, `P`, `NC`, `NA` |
| `observacion` | TEXT | Sí | — |
| `responsable_id` | BIGINT | Sí | FK → `usuario(id)`, `ON DELETE RESTRICT` |
| `fecha_respuesta` | TIMESTAMPTZ | No | Por defecto `now()` |
| `accion_mejora` | TEXT | Sí | Requerida para brechas en la interfaz |

Restricción única (`evaluacion_id`, `item_id`).

#### `evidencia`

| Campo | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | Clave primaria |
| `respuesta_id` | BIGINT | No | FK → `respuesta(id)`, `ON DELETE CASCADE` |
| `tipo` | ENUM | No | `ARCHIVO`, `ENLACE` |
| `nombre_original` | VARCHAR(255) | Sí | Solo para archivo |
| `ruta` | TEXT | Sí | Ruta relativa controlada, solo para archivo |
| `enlace` | TEXT | Sí | URL `https`, solo para enlace |
| `mime` | VARCHAR(100) | Sí | Solo para archivo |
| `tamano_bytes` | BIGINT | Sí | Solo para archivo |
| `descripcion` | TEXT | No | — |
| `creado_en` | TIMESTAMPTZ | No | — |

`CHECK ((tipo = 'ARCHIVO' AND ruta IS NOT NULL) OR (tipo = 'ENLACE' AND enlace IS NOT NULL))`.

### 6.3 Relaciones y reglas de integridad

| Relación | Cardinalidad | Borrado |
|---|---|---|
| `familia` → `norma` | 1 a N | Restringido si la norma existe |
| `norma` → `apartado` | 1 a N | En cascada |
| `apartado` → `item_verificacion` | 1 a N | En cascada; restringido si el ítem tiene respuestas |
| `norma` ↔ `norma` (relación) | N a M | En cascada |
| `organizacion` → `evaluacion` | 1 a N | Restringido |
| `norma` → `evaluacion` | 1 a N | Restringido |
| `usuario` → `evaluacion` | 1 a N | Restringido; los usuarios se desactivan, no se borran |
| `evaluacion` → `respuesta` | 1 a N | En cascada |
| `item_verificacion` → `respuesta` | 1 a N | Restringido |
| `respuesta` → `evidencia` | 1 a N | En cascada |
| `usuario` → `respuesta` | 1 a N | Restringido |

Reglas adicionales:

1. No se elimina una norma, apartado o ítem que tenga respuestas asociadas: se desactiva (`activo = false`) para conservar el historial.
2. El porcentaje y el estado de una evaluación se recalculan en el servidor al crear, editar o eliminar una respuesta.
3. Los ítems que no pertenecen a la norma de la evaluación se rechazan al responder.
4. El cierre de una evaluación guarda la instantánea de porcentaje, estado y contadores.

### 6.4 Diagrama entidad-relación

```mermaid
erDiagram
  FAMILIA ||--o{ NORMA : agrupa
  NORMA ||--o{ APARTADO : contiene
  APARTADO ||--o{ ITEM_VERIFICACION : contiene
  NORMA ||--o{ RELACION_NORMA : origen
  NORMA ||--o{ RELACION_NORMA : destino
  ORGANIZACION ||--o{ EVALUACION : registra
  NORMA ||--o{ EVALUACION : evalua
  USUARIO ||--o{ EVALUACION : realiza
  EVALUACION ||--o{ RESPUESTA : incluye
  ITEM_VERIFICACION ||--o{ RESPUESTA : responde
  USUARIO ||--o{ RESPUESTA : responsable
  RESPUESTA ||--o{ EVIDENCIA : adjunta

  FAMILIA {
    bigint id PK
    varchar nombre UK
    text descripcion
  }
  NORMA {
    bigint id PK
    bigint familia_id FK
    varchar codigo UK
    varchar tipo
    varchar tipo_acceso
  }
  APARTADO {
    bigint id PK
    bigint norma_id FK
    varchar codigo
    integer orden
  }
  ITEM_VERIFICACION {
    bigint id PK
    bigint apartado_id FK
    varchar codigo
    text enunciado
    varchar rol_responsable
  }
  RELACION_NORMA {
    bigint norma_origen_id PK
    bigint norma_destino_id PK
    varchar tipo
  }
  ORGANIZACION {
    bigint id PK
    varchar nombre
    integer num_personas
    varchar perfil_objetivo
  }
  EVALUACION {
    bigint id PK
    bigint organizacion_id FK
    bigint norma_id FK
    bigint evaluador_id FK
    numeric porcentaje
    varchar estado
  }
  RESPUESTA {
    bigint id PK
    bigint evaluacion_id FK
    bigint item_id FK
    char valor
    text observacion
    text accion_mejora
  }
  EVIDENCIA {
    bigint id PK
    bigint respuesta_id FK
    varchar tipo
    text ruta
    text enlace
  }
  USUARIO {
    bigint id PK
    varchar correo UK
    varchar rol
    text contrasena_hash
  }
```

### 6.5 Índices y restricciones

| Tabla | Índice o restricción | Motivo |
|---|---|---|
| `norma` | `UNIQUE (codigo)` | Evitar duplicar una parte del catálogo |
| `norma` | `INDEX (familia_id)`, `INDEX (tipo)` | Filtros de biblioteca |
| `apartado` | `UNIQUE (norma_id, codigo)` | Códigos únicos por norma |
| `item_verificacion` | `UNIQUE (apartado_id, codigo)` | Códigos únicos dentro del apartado |
| `respuesta` | `UNIQUE (evaluacion_id, item_id)` | Una respuesta vigente por ítem |
| `respuesta` | `INDEX (evaluacion_id)` | Carga de la lista de verificación |
| `evidencia` | `INDEX (respuesta_id)` | Evidencias por respuesta |
| `evaluacion` | `INDEX (organizacion_id, norma_id, iniciada_en)` | Historial y comparación |
| `usuario` | `UNIQUE (correo)` | Identificación del inicio de sesión |

### 6.6 Trazabilidad modelo → requisito

| Entidad | Requisitos que soporta |
|---|---|
| `familia`, `norma`, `relacion_norma` | RF-01, RF-02, RF-03, RF-04 |
| `apartado`, `item_verificacion` | RF-06, RF-07 |
| `organizacion`, `evaluacion` | RF-05, RF-09, RF-10, RF-14 |
| `respuesta` | RF-07, RF-08, RF-12 |
| `evidencia` | RF-08 |
| `usuario` | RF-15, RNF-03 |

## 7. Matriz de trazabilidad REQ → módulo → issue

| Requisito | Módulo | Issue | Rama prevista | Dueño | Sprint |
|---|---|---|---|---|---|
| RF-01 | M1 | [#12](https://github.com/Tenkenoz/ISO-Guia-29110/issues/12) | `feature/jonathan-library` | Jonathan | 2 |
| RF-02 | M2 | [#15](https://github.com/Tenkenoz/ISO-Guia-29110/issues/15) | `feature/carlos-standard-detail-links` | Carlos | 3A |
| RF-03 | M1 | [#12](https://github.com/Tenkenoz/ISO-Guia-29110/issues/12) | `feature/jonathan-library` | Jonathan | 2 |
| RF-04 | M3 | [#15](https://github.com/Tenkenoz/ISO-Guia-29110/issues/15) | `feature/carlos-standard-detail-links` | Carlos | 3A |
| RF-05 | M5 | [#10](https://github.com/Tenkenoz/ISO-Guia-29110/issues/10) | `feature/erick-organizations` | Erick | 2 |
| RF-06 | M4 | [#13](https://github.com/Tenkenoz/ISO-Guia-29110/issues/13) | `feature/sebastian-evaluation-checklist` | Sebastián | 2 |
| RF-07 | M4 | [#13](https://github.com/Tenkenoz/ISO-Guia-29110/issues/13) | `feature/sebastian-evaluation-checklist` | Sebastián | 2 |
| RF-08 | M4 | [#16](https://github.com/Tenkenoz/ISO-Guia-29110/issues/16) | `feature/sebastian-evidence-gaps` | Sebastián | 3A |
| RF-09 | M5 | [#17](https://github.com/Tenkenoz/ISO-Guia-29110/issues/17) | `feature/erick-metrics-service` | Erick | 3A |
| RF-10 | M5 | [#17](https://github.com/Tenkenoz/ISO-Guia-29110/issues/17) | `feature/erick-metrics-service` | Erick | 3A |
| RF-11 | M5 | [#19](https://github.com/Tenkenoz/ISO-Guia-29110/issues/19) | `feature/erick-dashboard` | Erick | 3A |
| RF-12 | M5 | [#16](https://github.com/Tenkenoz/ISO-Guia-29110/issues/16) | `feature/sebastian-evidence-gaps` | Sebastián | 3A |
| RF-13 | M6 | [#25](https://github.com/Tenkenoz/ISO-Guia-29110/issues/25) | `feature/erick-reports` | Erick | 3B |
| RF-14 | M5 | [#15](https://github.com/Tenkenoz/ISO-Guia-29110/issues/15) (absorbe #24) | `feature/carlos-s3-historial` | Carlos | 3B |
| RF-15 | M7 | [#23](https://github.com/Tenkenoz/ISO-Guia-29110/issues/23) | `feature/jonathan-admin-rbac` | Jonathan | 3B |
| RNF-01 | Transversal | [#26](https://github.com/Tenkenoz/ISO-Guia-29110/issues/26) | `test/sebastian-e2e` | Sebastián | 3B |
| RNF-02 | Transversal | [#8](https://github.com/Tenkenoz/ISO-Guia-29110/issues/8) | `feature/carlos-database-schema` | Carlos | 2 |
| RNF-03 | Transversal | [#9](https://github.com/Tenkenoz/ISO-Guia-29110/issues/9) | `feature/jonathan-ui-auth` | Jonathan | 2 |
| RNF-04 | Transversal | — | `test/erick-performance` | Erick | 3B |
| RNF-05 | Transversal | [#27](https://github.com/Tenkenoz/ISO-Guia-29110/issues/27) | `docs/carlos-manual-tecnico` | Carlos | 3B |
| RNF-06 | Transversal | [#27](https://github.com/Tenkenoz/ISO-Guia-29110/issues/27) | `docs/carlos-manual-tecnico` | Carlos | 3B |
| RNF-07 | Transversal | [#21](https://github.com/Tenkenoz/ISO-Guia-29110/issues/21) | `test/jonathan-auth-roles` | Jonathan | 3A |

Requisitos habilitantes sin requisito funcional directo: [#8](https://github.com/Tenkenoz/ISO-Guia-29110/issues/8) esquema y migraciones (modelo de la sección 6), [#11](https://github.com/Tenkenoz/ISO-Guia-29110/issues/11) catálogo inicial (RF-01 a RF-04) y [#20](https://github.com/Tenkenoz/ISO-Guia-29110/issues/20) contenido de listas (RF-06).

## 8. Criterios de aceptación del documento

- [ ] RF-01 a RF-15 con criterio de aceptación verificable y dueño.
- [ ] RNF-01 a RNF-07 con método de verificación.
- [ ] Reglas de cálculo y estados documentadas, incluidos los límites 39, 40, 79, 80, 99 y 100 %.
- [ ] Modelo de datos con las entidades mínimas de la guía: familia, norma, apartado, ítem, organización, evaluación, respuesta, evidencia y usuario.
- [ ] Diagrama entidad-relación consistente con las tablas de la sección 6.
- [ ] Matriz de trazabilidad REQ → módulo → issue completa.
- [ ] Consistencia con ARQ-01: capas, servicios, roles y cálculo en el backend.
- [ ] Revisión de Jonathan Jaguaco registrada en el pull request.
- [ ] Sin copias de documentos ISO o IEC protegidos.

## 9. Decisiones y asuntos abiertos

| Código | Tema | Decisión propuesta | Estado |
|---|---|---|---|
| D-01 | Motor de base de datos | PostgreSQL, confirmado en la decisión técnica del Sprint 1 (React + Spring Boot + PostgreSQL + JWT + Docker Compose, issue #36). El modelo lógico se mantiene independiente del motor. | Confirmada (Sprint 1, #36) |
| D-02 | Redondeo y estados | Aplicar los rangos sobre el valor exacto y mostrar un decimal (5.3). | Propuesta para revisión |
| D-03 | Todos los ítems no aplicables | Estado extendido «Sin ítems aplicables», sin porcentaje y excluido de los promedios del tablero (5.4, RN-04). | Confirmada (Sprint 1, #36) |
| D-04 | 0 % con respuestas | Se mantiene «No iniciado» y se distingue en la interfaz si hubo respuestas registradas. | Propuesta para revisión |
| D-05 | Indicador por organización | Lista de indicadores por norma; no se define promedio ponderado entre normas. | Propuesta para revisión |
| D-06 | Almacenamiento de evidencias | Archivos en almacenamiento local del servidor con ruta relativa controlada; enlaces validados. | Pendiente en #8 |
| D-07 | Clasificación de partes | Agrupación de la sección 1.2 validada con la carga del catálogo de #11: las guías 5-1-x se agrupan como guías. | Confirmada (Sprint 2, #11) |
| D-08 | Equipo de cuatro integrantes | Requiere autorización docente según PP-01; no cambia los requisitos del sistema. | Pendiente, a cargo de Erick |

## 10. Referencias

- Escuela Superior Politécnica del Ejército, Departamento de Ciencias de la Computación. (2026). *Guía de actividad práctica, proyecto final parcial 2: desarrollo del sistema ISO-Guía 29110*. Sangolquí, Ecuador.
- Grupo 1. (2026). *Plan integral de desarrollo del proyecto ISO-Guía 29110* (v1.0). Universidad de las Fuerzas Armadas ESPE.
- Jaguaco, J. (2026). *ARQ-01 Arquitectura inicial — ISO-Guía 29110*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Organización Internacional de Normalización / Comisión Electrotécnica Internacional. (2024a, 2025a, 2025b). *Familia ISO/IEC 29110* [referencias citadas en la guía de la asignatura]. No se reproduce contenido protegido.
