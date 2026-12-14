# DIS-01 Diseño físico de la base de datos — ISO-Guía 29110

| Campo | Detalle |
|---|---|
| Código | DIS-01 |
| Producto | Diseño físico de la base de datos |
| Proyecto | ISO-Guía 29110 (Grupo 1) |
| Autor | Carlos Caiza |
| Revisor | Jonathan Jaguaco |
| Sprint | 2 — Módulos obligatorios iniciales |
| Rama | `feature/carlos-database-schema` |
| Issue | [#8 — feat(database): crear esquema y migraciones iniciales](https://github.com/Tenkenoz/ISO-Guia-29110/issues/8) |
| Fecha | 3 de diciembre de 2026 |
| Estado | Borrador para revisión |

## Contenido

1. [Objetivo y alcance](#1-objetivo-y-alcance)
2. [Estrategia de migraciones](#2-estrategia-de-migraciones)
3. [Diccionario de tablas](#3-diccionario-de-tablas)
4. [Índices](#4-índices)
5. [Reglas de integridad](#5-reglas-de-integridad)
6. [Prueba de migración](#6-prueba-de-migración)
7. [Trazabilidad](#7-trazabilidad)
8. [Decisiones y pendientes](#8-decisiones-y-pendientes)
9. [Referencias](#9-referencias)

---

## 1. Objetivo y alcance

Documentar el esquema físico creado por la migración `V1__esquema_inicial.sql`, que materializa el modelo lógico aprobado en REQ-01 §6 sobre PostgreSQL 16.

Incluye tablas, tipos, restricciones, índices y reglas de integridad. El catálogo inicial y sus fuentes se documentan en CAT-01; las entidades JPA y los endpoints se integran en las issues posteriores del Sprint 2.

## 2. Estrategia de migraciones

| Aspecto | Decisión |
|---|---|
| Herramienta | Flyway, configurado en la base técnica del Sprint 2 (`spring.flyway.enabled=true`). |
| Ubicación | `backend/src/main/resources/db/migration` (classpath `db/migration`), la ruta que ya usa `application.yml`. |
| Nombre | `V<n>__<descripcion_en_snake_case>.sql` para el esquema y `R__<descripcion_en_snake_case>.sql` para datos de referencia. |
| Datos repetibles | `R__01_familia_iso29110.sql`, `R__02_catalogo_iso29110.sql` y `R__03_relaciones_iso29110.sql` cargan la familia, las catorce partes con su ficha y las relaciones entre ellas; se actualizan con `ON CONFLICT` cuando cambia su contenido (CAT-01). |
| Migraciones versionadas | `V1` esquema inicial (#8), `V2` refresh tokens (#46), `V3` organizaciones (#10), `V4__fichas_normas.sql` datos de ficha, verificación de fuentes y relaciones (#15) y `V5__reapertura_evaluacion.sql` auditoría de reaperturas (#15, RF-14). |
| Creación de esquema | Solo mediante migraciones versionadas. No se ejecuta DDL manual ni se usa `ddl-auto` para crear tablas. |
| Validación de entidades | `spring.jpa.hibernate.ddl-auto=validate`: las entidades JPA de las issues siguientes deben coincidir con este esquema. |
| Reversión | No se usan scripts `undo`; cada corrección se publica como una nueva migración `V<n>`. |

El directorio `database/` de la raíz conserva la documentación de la capa de datos; la ejecución sigue en el classpath del backend.

## 3. Diccionario de tablas

### 3.0 Diagrama de relaciones

El diagrama reproduce las relaciones físicas creadas por la migración; coincide con el diagrama lógico de REQ-01 §6.4.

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
```

### 3.1 `familia`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `codigo` | VARCHAR(30) | No | Único (V4). Identificador estable del contrato (`Family.code`), p. ej. `ISO-IEC-29110` |
| `nombre` | VARCHAR(120) | No | Único |
| `descripcion` | TEXT | No | — |
| `creado_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |
| `actualizado_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |

### 3.2 `norma`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `familia_id` | BIGINT | No | FK → `familia(id)`, `ON DELETE RESTRICT` |
| `codigo` | VARCHAR(20) | No | Único |
| `titulo` | VARCHAR(200) | No | — |
| `edicion` | VARCHAR(40) | No | — |
| `tipo` | VARCHAR(30) | No | `VISION_GENERAL`, `PERFIL`, `EVALUACION_CERTIFICACION`, `GUIA` |
| `audiencia` | TEXT | No | — |
| `proposito` | TEXT | No | — |
| `introduccion` | TEXT | No | Paráfrasis propia |
| `enlace_oficial` | VARCHAR(500) | No | Debe iniciar con `https://` |
| `tipo_acceso` | VARCHAR(20) | No | `GRATUITO`, `PAGO`, `INSTITUCIONAL`, `VERIFICAR` |
| `contenido_resumen` | TEXT | Sí | V4. Contenido principal en paráfrasis propia (`contentSummary`) |
| `fuente_cita` | TEXT | No | V4. Cita APA 7 de la ficha oficial (`sourceCitation`) |
| `estado_fuente` | VARCHAR(20) | No | V4. `VERIFICADO`, `PENDIENTE` (defecto), `NO_DISPONIBLE` (`sourceStatus`) |
| `fuente_verificada_en` | TIMESTAMP WITH TIME ZONE | Sí | V4. Obligatoria si `estado_fuente` no es `PENDIENTE` (`sourceVerifiedAt`) |
| `activo` | BOOLEAN | No | `TRUE` |
| `creado_en`, `actualizado_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |

### 3.3 `relacion_norma`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `norma_origen_id` | BIGINT | No | PK, FK → `norma(id)` `ON DELETE CASCADE` |
| `norma_destino_id` | BIGINT | No | PK, FK → `norma(id)` `ON DELETE CASCADE` |
| `tipo` | VARCHAR(40) | No | V4: `COMPLEMENTA`, `SE_BASA_EN`, `GUIA_DE`, `AMPLIA`, `EVALUA`, `CERTIFICA` |
| `descripcion` | TEXT | Sí | V4. Explicación de la relación para la ficha (`RelatedStandard.description`) |

`CHECK (norma_origen_id <> norma_destino_id)`. Sentido: la norma de origen *tipo* la norma de destino; por ejemplo, 29110-5-1-2 `GUIA_DE` 29110-4-1.

### 3.4 `apartado`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `norma_id` | BIGINT | No | FK → `norma(id)` `ON DELETE CASCADE` |
| `codigo` | VARCHAR(20) | No | Único por norma |
| `nombre` | VARCHAR(200) | No | — |
| `orden` | INTEGER | No | Único por norma |
| `activo` | BOOLEAN | No | `TRUE` |

### 3.5 `item_verificacion`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `apartado_id` | BIGINT | No | FK → `apartado(id)` `ON DELETE CASCADE` |
| `codigo` | VARCHAR(30) | No | Único por apartado |
| `enunciado` | TEXT | No | — |
| `producto_esperado` | TEXT | Sí | — |
| `rol_responsable` | VARCHAR(20) | Sí | — |
| `orden` | INTEGER | No | Único por apartado |
| `activo` | BOOLEAN | No | `TRUE` |

### 3.6 `usuario`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `nombre` | VARCHAR(120) | No | — |
| `correo` | VARCHAR(160) | No | Único sin distinguir mayúsculas mediante índice sobre `LOWER(correo)` |
| `contrasena_hash` | TEXT | No | Hash con sal, nunca texto plano |
| `rol` | VARCHAR(20) | No | `ADMINISTRADOR`, `EVALUADOR`, `CONSULTOR` |
| `activo` | BOOLEAN | No | `TRUE` |
| `creado_en`, `actualizado_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |

### 3.7 `organizacion`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `nombre` | VARCHAR(160) | No | — |
| `num_personas` | INTEGER | No | `CHECK (num_personas > 0)` |
| `perfil_objetivo` | VARCHAR(20) | No | `ENTRADA`, `BASICO`, `INTERMEDIO`, `AVANZADO` |
| `activo` | BOOLEAN | No | `TRUE` |
| `creado_en`, `actualizado_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |

### 3.8 `evaluacion`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `organizacion_id` | BIGINT | No | FK → `organizacion(id)` `ON DELETE RESTRICT` |
| `norma_id` | BIGINT | No | FK → `norma(id)` `ON DELETE RESTRICT` |
| `evaluador_id` | BIGINT | No | FK → `usuario(id)` `ON DELETE RESTRICT` |
| `iniciada_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |
| `cerrada_en` | TIMESTAMP WITH TIME ZONE | Sí | `cerrada_en >= iniciada_en` |
| `porcentaje` | NUMERIC(5,2) | Sí | Entre 0 y 100 |
| `estado` | VARCHAR(30) | Sí | `NO_INICIADO`, `EN_INICIO`, `EN_PROGRESO`, `CASI_CONFORME`, `CONFORME`, `SIN_APLICABLES` |
| `total_items`, `cumple`, `parcial`, `no_cumple`, `no_aplica` | INTEGER | Sí | No negativos |
| `creado_en`, `actualizado_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |

Ciclo de vida (RF-14, REQ-01 RN-08): mientras `cerrada_en` es nulo la evaluación está en curso y `porcentaje`, `estado` y contadores quedan nulos; el resultado se calcula en vivo sobre el checklist activo. `POST /assessments/{id}/finalize` exige todos los ítems respondidos y escribe en estas columnas el resultado de ese momento (instantánea); desde entonces la evaluación es de solo lectura y métricas, tablero, informes e historial usan esos valores aunque cambie el checklist. `porcentaje` se guarda con dos decimales y `estado` usa `SIN_APLICABLES` para `SIN_ITEMS_APLICABLES`. Reabrir copia la instantánea a `evaluacion_reapertura` (§3.11) y vuelve a dejar estas columnas en nulo.

### 3.9 `respuesta`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `evaluacion_id` | BIGINT | No | FK → `evaluacion(id)` `ON DELETE CASCADE` |
| `item_id` | BIGINT | No | FK → `item_verificacion(id)` `ON DELETE RESTRICT` |
| `valor` | VARCHAR(2) | No | `C`, `P`, `NC`, `NA` |
| `observacion` | TEXT | Sí | — |
| `responsable_id` | BIGINT | Sí | FK → `usuario(id)` `ON DELETE RESTRICT` |
| `fecha_respuesta` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |
| `accion_mejora` | TEXT | Sí | — |

`UNIQUE (evaluacion_id, item_id)`.

### 3.10 `evidencia`

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `respuesta_id` | BIGINT | No | FK → `respuesta(id)` `ON DELETE CASCADE` |
| `tipo` | VARCHAR(10) | No | `ARCHIVO`, `ENLACE` |
| `nombre_original` | VARCHAR(255) | Sí | Solo tipo archivo |
| `ruta` | VARCHAR(1000) | Sí | Solo tipo archivo; ruta relativa controlada |
| `enlace` | VARCHAR(1000) | Sí | Solo tipo enlace |
| `mime` | VARCHAR(100) | Sí | Solo tipo archivo |
| `tamano_bytes` | BIGINT | Sí | No negativo |
| `descripcion` | TEXT | No | — |
| `creado_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP` |

`CHECK` de origen: un archivo exige `ruta` y no admite `enlace`; un enlace exige `enlace` y no admite `ruta`.

### 3.11 `evaluacion_reapertura` (V5)

Auditoría de reaperturas: una fila por reapertura, con el resultado congelado que tenía la evaluación antes de reabrirse. Así ningún resultado cerrado se pierde ni se recalcula en silencio.

| Columna | Tipo | Nulo | Restricción |
|---|---|---|---|
| `id` | BIGINT | No | PK, identidad |
| `evaluacion_id` | BIGINT | No | FK → `evaluacion(id)` `ON DELETE CASCADE` |
| `reabierta_en` | TIMESTAMP WITH TIME ZONE | No | `CURRENT_TIMESTAMP`; `>= cerrada_en_anterior` |
| `reabierta_por` | BIGINT | No | FK → `usuario(id)` `ON DELETE RESTRICT` |
| `motivo` | VARCHAR(500) | No | No vacío |
| `cerrada_en_anterior` | TIMESTAMP WITH TIME ZONE | No | Cierre que se deshace |
| `porcentaje_anterior` | NUMERIC(5,2) | Sí | Entre 0 y 100; nulo si no había ítems aplicables |
| `estado_anterior` | VARCHAR(30) | Sí | Mismo catálogo que `evaluacion.estado` |
| `total_items_anterior`, `cumple_anterior`, `parcial_anterior`, `no_cumple_anterior`, `no_aplica_anterior` | INTEGER | Sí | Conteos de la instantánea |

El estado y los conteos solo son nulos si la fila se cerró antes de RF-14 sin guardar resultado.

## 4. Índices

| Índice | Tabla | Columnas | Uso |
|---|---|---|---|
| `idx_norma_familia` | `norma` | `familia_id` | Agrupar la biblioteca por familia |
| `idx_norma_tipo` | `norma` | `tipo` | Filtro por tipo de documento (RF-01) |
| `idx_apartado_norma` | `apartado` | `norma_id` | Árbol de apartados de una norma |
| `idx_item_apartado` | `item_verificacion` | `apartado_id` | Carga de la lista de verificación |
| `idx_relacion_norma_destino` | `relacion_norma` | `norma_destino_id` | Relaciones entrantes de una ficha (V4); la PK cubre las salientes |
| `idx_evaluacion_historial` | `evaluacion` | `organizacion_id`, `norma_id`, `iniciada_en` | Historial y comparación (RF-14) |
| `idx_respuesta_evaluacion` | `respuesta` | `evaluacion_id` | Respuestas de una evaluación |
| `idx_respuesta_item` | `respuesta` | `item_id` | Integridad referencial y reportes |
| `idx_evidencia_respuesta` | `evidencia` | `respuesta_id` | Evidencias de una respuesta |
| `idx_reapertura_evaluacion` | `evaluacion_reapertura` | `evaluacion_id`, `reabierta_en` | Reaperturas de una evaluación en el historial (V5) |

Además existen los índices implícitos de claves primarias y restricciones únicas.

## 5. Reglas de integridad

| Relación | Borrado | Regla |
|---|---|---|
| `familia` → `norma` | `RESTRICT` | No se borra una familia con normas |
| `norma` → `apartado` | `CASCADE` | Los apartados desaparecen con su norma |
| `apartado` → `item_verificacion` | `CASCADE` | Los ítems desaparecen con su apartado |
| `norma` ↔ `relacion_norma` | `CASCADE` | Las relaciones desaparecen con cualquiera de sus normas |
| `organizacion` → `evaluacion` | `RESTRICT` | No se borra una organización evaluada |
| `norma` → `evaluacion` | `RESTRICT` | No se borra una norma evaluada |
| `usuario` → `evaluacion` / `respuesta` | `RESTRICT` | Los usuarios se desactivan, no se borran |
| `evaluacion` → `respuesta` | `CASCADE` | Las respuestas pertenecen a la evaluación |
| `item_verificacion` → `respuesta` | `RESTRICT` | No se borra un ítem con respuestas; se desactiva |
| `respuesta` → `evidencia` | `CASCADE` | Las evidencias pertenecen a la respuesta |
| `evaluacion` → `evaluacion_reapertura` | `CASCADE` | La auditoría pertenece a la evaluación (V5) |
| `usuario` → `evaluacion_reapertura` | `RESTRICT` | Quien reabrió se conserva (V5) |

Restricciones `CHECK` relevantes:

- `norma.tipo` y `norma.tipo_acceso` limitados a los catálogos de REQ-01.
- `norma.enlace_oficial` debe iniciar con `https://`.
- `norma.estado_fuente` limitado a `VERIFICADO`, `PENDIENTE` y `NO_DISPONIBLE`; si no es `PENDIENTE`, exige `fuente_verificada_en` (V4).
- `relacion_norma.tipo` limitado al catálogo cerrado de relaciones (V4).
- `usuario.rol` limitado a `ADMINISTRADOR`, `EVALUADOR` y `CONSULTOR`.
- `organizacion.num_personas > 0` y perfil dentro del catálogo.
- `evaluacion.porcentaje` entre 0 y 100; contadores no negativos; `cerrada_en >= iniciada_en`.
- `respuesta.valor` limitado a `C`, `P`, `NC`, `NA`.
- `evidencia.tipo` limitado a `ARCHIVO` y `ENLACE`, con origen coherente.

Los estados de aplicación incluyen `SIN_APLICABLES`, aprobado en el cierre del Sprint 1 (issue #36), para el caso `T - NA = 0` de REQ-01 §5.4.

## 6. Prueba de migración

La clase `MigracionInicialTest` levanta un contenedor PostgreSQL 16 con Testcontainers, deja que Flyway aplique `V1__esquema_inicial.sql` y verifica:

1. Que existen las diez tablas del modelo y `flyway_schema_history`.
2. Que la migración quedó registrada como exitosa.
3. Que la restricción única de `apartado (norma_id, codigo)` rechaza un código duplicado dentro de la misma norma.

```bash
cd backend
./mvnw test -Dtest=MigracionInicialTest
```

La prueba forma parte de `./mvnw test`, que el CI ejecuta en cada pull request hacia `develop`. Requiere Docker disponible en el ejecutor.

`V4` agrega dos pruebas sobre PostgreSQL 16:

- `CatalogoFichasTest`: contenido principal, cita y verificación de las catorce fichas, código de familia, diecinueve relaciones y rechazo de tipos o estados fuera de catálogo.
- `MigracionFichasActualizacionTest`: aplica `V4` sobre una base en `V3` que ya tiene familias y normas; la familia ISO recibe su código, otra familia uno provisional (`FAMILIA-<id>`) y una norma previa una cita provisional con estado `PENDIENTE`, sin perder datos. También comprueba que `V5` se aplica sobre esa base existente.

`V5` se prueba en `HistoryPostgresIntegrationTest` (PostgreSQL 16): finalizar congela el resultado, reabrir exige motivo y conserva el resultado anterior, y el historial lo muestra tras volver a finalizar.

## 7. Trazabilidad

| Elemento | Referencia |
|---|---|
| Requisito del modelo | REQ-01 §6 (entidades, relaciones y reglas) |
| Decisión de motor | Issue #36: PostgreSQL confirmado |
| Issue de implementación | #8 (V1); #15 (V4, V5) |
| Requisitos cubiertos | Modelo de RF-01 a RF-15; persistencia de RNF-02 |
| Diagrama entidad-relación | REQ-01 §6.4 (los nombres físicos coinciden) |

## 8. Decisiones y pendientes

| Código | Tema | Decisión | Estado |
|---|---|---|---|
| D-01 | Motor | PostgreSQL 16 | Confirmado (issue #36) |
| D-03 | Todos los ítems no aplicables | Estado `SIN_APLICABLES` en `evaluacion.estado` | Confirmado (issue #36) |
| D-07 | Historial frente a cambios de checklist (RF-14) | Resultado congelado al finalizar en `evaluacion`; reapertura auditada en `evaluacion_reapertura` con el resultado anterior; las evaluaciones en curso se calculan en vivo | Implementado en #15 (V5); pendiente revisión ajena |
| D-06 | Almacenamiento de evidencias | La tabla guarda ruta relativa o enlace; la ruta base se configura con `app.evidence-storage-path` | Pendiente de implementación en #16 |
| — | Tipos de dominio | `VARCHAR` + `CHECK` en lugar de `ENUM` nativo para simplificar migraciones y pruebas; los valores siguen cerrados | Decisión de diseño |
| — | Identificadores | `BIGINT GENERATED BY DEFAULT AS IDENTITY` | Decisión de diseño |
| — | Marcas de tiempo | `TIMESTAMP WITH TIME ZONE` con `CURRENT_TIMESTAMP` | Decisión de diseño |
| — | Datos iniciales | Catálogo cargado en #11 mediante `R__02_catalogo_iso29110.sql`; checklists de ejemplo en #20 con la misma estrategia | Catálogo cargado; checklists pendientes |
| — | Entidades JPA | Deben mapear este esquema con `ddl-auto=validate` en las issues funcionales | Pendiente |

## 9. Referencias

- Caiza, C. (2026). *REQ-01 Especificación de requisitos y modelo de datos*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Jaguaco, J. (2026). *ARQ-01 Arquitectura inicial*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Escuela Superior Politécnica del Ejército. (2026). *Guía de actividad práctica, proyecto final parcial 2*.
- Grupo 1. (2026). *Plan integral de desarrollo del proyecto ISO-Guía 29110* (v1.0).
