# CAT-01 Catálogo inicial ISO/IEC 29110 — ISO-Guía 29110

| Campo | Detalle |
|---|---|
| Código | CAT-01 |
| Producto | Catálogo inicial de normas y fuentes |
| Proyecto | ISO-Guía 29110 (Grupo 1) |
| Autor | Carlos Caiza |
| Revisor | Jonathan Jaguaco |
| Sprint | 2 — Módulos obligatorios iniciales |
| Rama | `data/carlos-standards-catalog` |
| Issue | [#11 — data(standards): cargar catálogo inicial ISO 29110](https://github.com/Tenkenoz/ISO-Guia-29110/issues/11) |
| Fecha de carga | 6 de diciembre de 2026 |
| Fecha de verificación de fuentes | 6 de diciembre de 2026; nueva verificación de enlaces el 9 de diciembre de 2026 (§7.4) |
| Actualización | [#15 — feat(standards): implementar fichas y enlaces oficiales](https://github.com/Tenkenoz/ISO-Guia-29110/issues/15): contenido principal, citas, relaciones y verificación de enlaces (rama `feature/carlos-standard-detail-links`) |
| Estado | Borrador para revisión |

## Contenido

1. [Objetivo y alcance](#1-objetivo-y-alcance)
2. [Método de carga](#2-método-de-carga)
3. [Catálogo verificado](#3-catálogo-verificado)
4. [Clasificación por tipo](#4-clasificación-por-tipo)
5. [Vigencia de las ediciones](#5-vigencia-de-las-ediciones)
6. [Derechos de autor y acceso](#6-derechos-de-autor-y-acceso)
7. [Contenido de las fichas y fuentes](#7-contenido-de-las-fichas-y-fuentes)
8. [Relaciones entre partes](#8-relaciones-entre-partes)
9. [Validación](#9-validación)
10. [Trazabilidad](#10-trazabilidad)
11. [Pendientes](#11-pendientes)
12. [Referencias](#12-referencias)

---

## 1. Objetivo y alcance

Cargar en la base de datos las catorce partes de la familia ISO/IEC 29110 exigidas por la Tabla 6 de la guía de la actividad, con código, título resumido, edición, tipo, audiencia, propósito, introducción propia, enlace oficial y tipo de acceso. Este catálogo habilita la biblioteca (RF-01), las fichas (RF-02), el mapa (RF-03) y el botón de acceso oficial (RF-04).

El contenido es de elaboración propia a partir de fuentes públicas: la guía de la actividad, el plan del proyecto y las fichas públicas del catálogo ISO. No se copian ni almacenan documentos protegidos; el sistema solo guarda metadatos, paráfrasis y enlaces oficiales.

## 2. Método de carga

| Elemento | Ubicación | Estrategia |
|---|---|---|
| Familia | `R__01_familia_iso29110.sql` | Migración repetible; `ON CONFLICT (nombre)` |
| Normas | `R__02_catalogo_iso29110.sql` | Migración repetible; `ON CONFLICT (codigo)` |
| Relaciones | `R__03_relaciones_iso29110.sql` | Migración repetible; `ON CONFLICT (norma_origen_id, norma_destino_id)` |
| Columnas de ficha | `V4__fichas_normas.sql` | Migración versionada (#15); ver DIS-01 §3 |

Las migraciones repetibles se ejecutan con Flyway al arrancar el backend o al correr las pruebas. Se vuelven a aplicar únicamente cuando cambia su checksum, de modo que una actualización del catálogo no exige borrar la base ni crear otra migración versionada.

Cada fila incluye los campos del modelo `norma` definido en REQ-01 y materializado en DIS-01. Los textos de `proposito` e `introduccion` son paráfrasis propia; los títulos conservan el resumen en español de la Tabla 6 para facilitar la navegación. La sección 3 incluye denominaciones descriptivas abreviadas en inglés, no títulos oficiales completos; las fichas ISO enlazadas son la fuente de los títulos oficiales.

## 3. Catálogo verificado

Los identificadores de las URLs se comprobaron uno a uno contra la ficha pública del catálogo ISO el 6 de diciembre de 2026. El precio se tomó de la misma ficha; `CHF 0` se registró como `GRATUITO`, un precio mayor a cero como `PAGO` y los casos sin precio público verificable como `VERIFICAR`.

| Código | Título resumido | Edición Tabla 6 | Denominación descriptiva abreviada (no título oficial completo) | URL verificada | Acceso |
|---|---|---|---|---|---|
| 29110-1-1 | Visión general | 2024 | ISO/IEC 29110-1-1:2024 — Overview | https://www.iso.org/standard/85337.html | GRATUITO (CHF 0) |
| 29110-1-2 | Vocabulario | 2024 | ISO/IEC 29110-1-2:2024 — Vocabulary | https://www.iso.org/standard/85338.html | GRATUITO (CHF 0) |
| 29110-2-1 | Marco y taxonomía de perfiles | 2015 | ISO/IEC 29110-2-1:2015 — Framework and taxonomy | https://www.iso.org/standard/62712.html | PAGO (CHF 159) |
| 29110-3-1 | Guía de evaluación | 2020 | ISO/IEC TR 29110-3-1:2020 — Process assessment guide | https://www.iso.org/standard/71951.html | PAGO (CHF 227) |
| 29110-3-2 | Esquema de certificación de conformidad | 2018 + Amd 1:2025 | ISO/IEC 29110-3-2:2018 — Conformity certification scheme | https://www.iso.org/standard/62732.html | PAGO (CHF 135, norma base) |
| 29110-4-1 | Especificaciones de perfiles de software | 2018 | ISO/IEC 29110-4-1:2018 — Software engineering, profile specifications: Generic profile group | https://www.iso.org/standard/67223.html | PAGO (CHF 100) |
| 29110-5-1-1 | Guía del Perfil de Entrada | 2012 | ISO/IEC TR 29110-5-1-1:2012 — Management and engineering guide: Generic profile group, Entry profile | https://www.iso.org/standard/60389.html | GRATUITO (retirada, edición gratuita) |
| 29110-5-1-2 | Guía del Perfil Básico | 2011 | ISO/IEC TR 29110-5-1-2:2011 — Management and engineering guide: Generic profile group, Basic profile | https://www.iso.org/standard/51153.html | GRATUITO (retirada, edición gratuita) |
| 29110-5-1-3 | Guía del Perfil Intermedio | 2017 | ISO/IEC TR 29110-5-1-3:2017 — Software engineering guidelines for the generic Intermediate profile | https://www.iso.org/standard/69603.html | PAGO (CHF 204) |
| 29110-5-1-4 | Guía del Perfil Avanzado | 2018 | ISO/IEC TR 29110-5-1-4:2018 — Software engineering guidelines for the generic Advanced profile | https://www.iso.org/standard/72898.html | PAGO (CHF 227) |
| 29110-5-3 | Guía de prestación de servicios | 2018 | ISO/IEC TR 29110-5-3:2018 — Service delivery guidelines | https://www.iso.org/standard/69049.html | PAGO (CHF 159) |
| 29110-5-4 | Guía de desarrollo ágil | 2025 | ISO/IEC 29110-5-4:2025 — Agile software development guidelines | https://www.iso.org/standard/82668.html | GRATUITO (CHF 0) |
| 29110-5-6-1 | Guía de ingeniería de sistemas — Entrada | 2015 | ISO/IEC TR 29110-5-6-1:2015 — Systems engineering guidelines for the generic entry profile | https://www.iso.org/standard/66342.html | GRATUITO (CHF 0) |
| 29110-5-6-2 | Guía de ingeniería de sistemas — Básico | 2014 | ISO/IEC TR 29110-5-6-2:2014 — Systems engineering guidelines for the generic Basic profile | https://www.iso.org/standard/63371.html | GRATUITO (CHF 0) |

Nota: la ficha ISO de 29110-3-2:2018 muestra CHF 135 para la norma base. La enmienda 1:2025 se ofrece por separado (CHF 18) en https://www.iso.org/standard/91116.html; esos importes no representan un precio de edición compuesta.

## 4. Clasificación por tipo

RF-01 exige agrupar las partes en visión general, perfiles, evaluación y certificación, y guías. La clasificación aplicada es:

| `tipo` | Partes | Criterio |
|---|---|---|
| `VISION_GENERAL` | 29110-1-1, 29110-1-2 | Visión general y vocabulario común |
| `PERFIL` | 29110-2-1, 29110-4-1 | Marco para definir perfiles y especificaciones normativas |
| `EVALUACION_CERTIFICACION` | 29110-3-1, 29110-3-2 | Evaluación de procesos y certificación de conformidad |
| `GUIA` | 29110-5-1-1, 29110-5-1-2, 29110-5-1-3, 29110-5-1-4, 29110-5-3, 29110-5-4, 29110-5-6-1, 29110-5-6-2 | Guías de gestión, ingeniería, servicios, agilidad y sistemas |

Esta clasificación resuelve D-07 de REQ-01 y es consistente con los bloques de contenido del plan: las guías de los perfiles 5-1-x se agrupan como guías, no como especificaciones de perfil. La sección 1.2 de REQ-01 se actualiza en este mismo cambio para que la biblioteca use un único criterio.

## 5. Vigencia de las ediciones

El catálogo conserva las ediciones exigidas por la Tabla 6 de la guía, que es el criterio de aceptación de la actividad. Durante la verificación se encontraron diferencias de vigencia que deben quedar visibles para el equipo y para la ficha de cada norma:

| Código | Situación observada el 6 de diciembre de 2026 |
|---|---|
| 29110-2-1 | Publicada en 2015; existe la enmienda 1:2022 con ficha propia (https://www.iso.org/standard/82492.html). La Tabla 6 solo exige 2015. |
| 29110-3-2 | Publicada en 2018; existe la enmienda 1:2025 (https://www.iso.org/standard/91116.html). La edición compuesta se registra en el campo `edicion`. |
| 29110-5-1-1 | La edición 2012 está retirada (https://www.iso.org/standard/60389.html) y el catálogo lista la edición 2025 (https://www.iso.org/standard/85420.html). |
| 29110-5-1-2 | La edición 2011 está retirada (https://www.iso.org/standard/51153.html) y el catálogo lista la edición 2025 (https://www.iso.org/standard/82669.html). |
| 29110-5-1-3 | Publicada en 2017 con estado «será revisada»; existe un proyecto de nueva edición en desarrollo (https://www.iso.org/standard/86298.html). |
| 29110-5-1-4 | Publicada en 2018 con estado «será revisada»; existe un proyecto de nueva edición en desarrollo (https://www.iso.org/standard/86299.html). |
| 29110-5-3 | Publicada en 2018; existe un proyecto de actualización en desarrollo (https://www.iso.org/standard/86302.html). |
| 29110-5-6-1, 29110-5-6-2 | Publicadas en 2015 y 2014; existen proyectos de actualización en desarrollo (https://www.iso.org/standard/86341.html y https://www.iso.org/standard/86342.html). |

Decisión: se mantiene la edición de la Tabla 6 en el campo `edicion` para que las fichas respondan literalmente al alcance evaluado. Las diferencias se conservan como nota de vigencia en este documento y en la introducción de las fichas afectadas. Cualquier migración a las ediciones 2025 requiere una decisión del equipo y, si corresponde, confirmación docente.

## 6. Derechos de autor y acceso

- No se almacenan copias de normas ISO o IEC. Los botones apuntan a la ficha oficial del catálogo ISO.
- El tipo de acceso es un dato verificado, no una copia del texto de la guía. La Tabla 6 usa las expresiones «Catálogo ISO» y «Verificar»; en este catálogo se traducen a `PAGO`, `GRATUITO` o `VERIFICAR` según la ficha pública.
- Cuatro partes marcadas en la guía como «Catálogo ISO» o «Verificar» resultaron gratuitas en la ficha oficial: 29110-1-2, 29110-5-4, 29110-5-6-1 y 29110-5-6-2. Se registra `GRATUITO` para reflejar el acceso real.
- Las partes retiradas 29110-5-1-1:2012 y 29110-5-1-2:2011 se distribuyen sin costo en el catálogo público de la serie (por ejemplo, upto25.net y BSB Edge), por lo que se registran como `GRATUITO` y dejan de quedar pendientes como `VERIFICAR`.
- Las introducciones son paráfrasis propia. No se reproducen tablas, definiciones ni fragmentos de las normas.

## 7. Contenido de las fichas y fuentes

### 7.1 Elementos de la ficha

RF-02 exige que cada ficha presente propósito, audiencia, contenido principal, fuentes citadas y enlaces; RF-04, el botón al documento oficial con su tipo de acceso. Cada elemento tiene una columna propia y un campo del contrato `StandardDetail` (`docs/api/openapi.yaml`):

| Elemento | Columna | Campo del contrato | Origen |
|---|---|---|---|
| Propósito | `proposito` | `purpose` | #11 |
| Audiencia | `audiencia` | `audience` | #11 |
| Introducción y vigencia | `introduccion` | `introduction` | #11 |
| Contenido principal | `contenido_resumen` | `contentSummary` | #15 |
| Fuente citada | `fuente_cita` | `sourceCitation` | #15 |
| Enlace oficial | `enlace_oficial` | `officialUrl` | #11 |
| Tipo de acceso | `tipo_acceso` | `accessType` | #11 |
| Verificación del enlace | `estado_fuente`, `fuente_verificada_en` | `sourceStatus`, `sourceVerifiedAt` | #15 |
| Relaciones | `relacion_norma` | `relatedStandards` | #15 (§8) |
| Código de familia | `familia.codigo` | `family.code` | #15 |

### 7.2 Contenido principal

El contenido principal de cada parte se redactó en español, con paráfrasis propia, a partir del resumen público que muestra la ficha del catálogo ISO de esa parte, consultado el 9 de diciembre de 2026. No se copian oraciones del resumen ni se usa contenido del documento protegido. El criterio de RF-02 exige además una revisión por muestreo de otro integrante (§11).

### 7.3 Cita de la fuente

Cada ficha cita su fuente oficial en formato APA 7 para normas, con el título oficial en inglés tomado de la ficha ISO:

```text
International Organization for Standardization & International Electrotechnical Commission. (Año). Título oficial (Designación). URL
```

Ejemplo: International Organization for Standardization & International Electrotechnical Commission. (2017). Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 5-1-3: Software engineering — Management and engineering guide: Generic profile group — Intermediate profile (ISO/IEC TR 29110-5-1-3:2017). https://www.iso.org/standard/69603.html

La cita de 29110-3-2 agrega la enmienda 1:2025 (ficha 91116), cuyo título oficial confirma la eliminación del requisito de recertificación cada tres años que menciona la introducción.

### 7.4 Verificación de enlaces

`scripts/verificar-enlaces-oficiales.sh` comprueba cada enlace oficial: reintenta cuando la protección anti-bots del sitio ISO responde 403, exige HTTP 200, confirma que el título de la ficha contiene el código esperado y registra el estado de publicación ISO. Un 403 persistente se informa como `NO_CONCLUYENTE` y no como enlace roto. El registro de cada ejecución está en [`docs/testing/ENLACES-OFICIALES.md`](../testing/ENLACES-OFICIALES.md).

Resultado del 9 de diciembre de 2026: 14 de 14 enlaces correctos; 29110-5-1-1 y 29110-5-1-2 figuran como `Withdrawn` en el catálogo ISO, de acuerdo con §5. La semilla registra `estado_fuente = VERIFICADO` con esa fecha. La verificación se repite antes de cada entrega (RN-10).

## 8. Relaciones entre partes

### 8.1 Tipos de relación

| Tipo | Significado (origen → destino) | Forma inversa en la ficha del destino |
|---|---|---|
| `COMPLEMENTA` | El origen aporta información que completa al destino. | `COMPLEMENTADA_POR` |
| `SE_BASA_EN` | El origen se construye sobre la estructura o las reglas del destino. | `BASE_DE` |
| `GUIA_DE` | El origen es la guía de implementación del perfil especificado en el destino. | `GUIADA_POR` |
| `AMPLIA` | El origen es el siguiente nivel de la hoja de ruta respecto del destino. | `AMPLIADA_POR` |
| `EVALUA` | El origen orienta la evaluación de procesos frente al destino. | `EVALUADA_POR` |
| `CERTIFICA` | El origen define la certificación de conformidad con el destino. | `CERTIFICADA_POR` |

La base de datos y el mapa guardan cada relación una sola vez, en sentido origen → destino. La ficha (`GET /api/v1/standards/{standardId}`) muestra las relaciones de la norma en ambos sentidos: las salientes con el tipo directo y las entrantes con la forma inversa, para que siempre se lean desde la norma consultada (p. ej., la ficha de 4-1 muestra «`GUIADA_POR` 29110-5-1-2»). Las formas inversas sólo existen en la API.

### 8.2 Relaciones cargadas

Las relaciones son una interpretación propia del equipo. El sustento de cada una es el resumen público de las fichas ISO consultadas el 9 de diciembre de 2026, salvo donde se indica.

| Origen | Tipo | Destino | Sustento |
|---|---|---|---|
| 29110-1-2 | `COMPLEMENTA` | 29110-1-1 | 1-2 define los términos comunes de la serie que presenta 1-1. |
| 29110-2-1 | `COMPLEMENTA` | 29110-1-1 | 1-1 introduce la taxonomía de perfiles; 2-1 establece su lógica y elementos comunes. |
| 29110-4-1 | `SE_BASA_EN` | 29110-2-1 | 2-1 fija los elementos comunes a todos los perfiles normalizados. |
| 29110-3-1 | `EVALUA` | 29110-4-1 | 3-1 se aplica a todos los perfiles para evaluar su conformidad. |
| 29110-3-2 | `CERTIFICA` | 29110-4-1 | 3-2 certifica la implementación conforme a las especificaciones de perfil 4-m. |
| 29110-3-2 | `COMPLEMENTA` | 29110-3-1 | Interpretación del equipo: la certificación de tercera parte complementa la evaluación. |
| 29110-5-1-1 | `GUIA_DE` | 29110-4-1 | 5-1-1 es la guía del perfil de Entrada descrito en 4-1. |
| 29110-5-1-2 | `GUIA_DE` | 29110-4-1 | 5-1-2 es la guía del Perfil Básico especificado en 4-1. |
| 29110-5-1-3 | `GUIA_DE` | 29110-4-1 | 4-1 identifica los requisitos de las tareas y productos de 5-1-3. |
| 29110-5-1-4 | `GUIA_DE` | 29110-4-1 | 4-1 identifica los requisitos de las tareas y productos de 5-1-4. |
| 29110-5-1-2 | `AMPLIA` | 29110-5-1-1 | Hoja de ruta Entrada → Básico → Intermedio → Avanzado (resumen de 5-1-4). |
| 29110-5-1-3 | `AMPLIA` | 29110-5-1-2 | 5-1-3 se desarrolló modificando y agregando elementos a la guía del Perfil Básico. |
| 29110-5-1-4 | `AMPLIA` | 29110-5-1-3 | 5-1-4 es el cuarto perfil de la hoja de ruta. |
| 29110-5-3 | `COMPLEMENTA` | 29110-5-1-3 | 5-1-3 remite a 5-3 para los servicios posteriores a la entrega. |
| 29110-5-3 | `COMPLEMENTA` | 29110-5-1-4 | 5-1-4 remite a 5-3 para los servicios posteriores a la entrega. |
| 29110-5-4 | `COMPLEMENTA` | 29110-5-1-2 | El resumen oficial menciona prácticas de la serie en general; la relación con el Perfil Básico sigue la introducción cargada en #11. Confirmar con el documento. |
| 29110-5-6-1 | `COMPLEMENTA` | 29110-5-1-1 | 5-6-1 recomienda la guía 5-1-1 para el software que forma parte del sistema. |
| 29110-5-6-2 | `COMPLEMENTA` | 29110-5-1-2 | 5-6-2 recomienda la guía 5-1-2 para el software que forma parte del sistema. |
| 29110-5-6-2 | `AMPLIA` | 29110-5-6-1 | Misma hoja de ruta Entrada → Básico en ingeniería de sistemas. |

Las 14 partes participan en al menos una relación, de modo que el mapa (RF-03) no tiene nodos aislados. Las especificaciones de ingeniería de sistemas (29110-4-6) no forman parte de la Tabla 6; por eso 5-6-1 y 5-6-2 no se enlazan con una especificación.

## 9. Validación

La clase `MigracionInicialTest` levanta PostgreSQL 16 con Testcontainers, aplica la migración `V1` y las migraciones repetibles, y comprueba:

1. Que las diez tablas del modelo existen y Flyway registra la migración exitosa.
2. Que existen las catorce partes del catálogo con enlace oficial y tipo de acceso, y que cada código apunta a su ficha ISO esperada.
3. Que se mantiene la restricción de códigos únicos de apartado.
4. Que se mantiene la restricción de correos sin distinguir mayúsculas.

```bash
cd backend
./mvnw test
```

Resultado de la ejecución local del 6 de diciembre de 2026: 7 pruebas, 0 fallos, `BUILD SUCCESS`. La prueba se ejecuta en cada pull request hacia `develop` mediante el job `backend` de CI.

Con #15 se agregan:

5. `CatalogoFichasTest`: las catorce fichas tienen contenido principal, cita APA 7 con su URL y designación, y enlace verificado con fecha; los enlaces son fichas HTTPS del catálogo ISO; la familia tiene código; existen las diecinueve relaciones con su descripción y ninguna parte queda aislada; se rechazan tipos de relación y estados de fuente fuera de catálogo.
6. `MigracionFichasActualizacionTest`: `V4` se aplica sobre una base existente en `V3` sin perder familias ni normas previas.
7. `scripts/verificar-enlaces-oficiales.sh`: verificación en línea de los enlaces (§7.4); no forma parte del CI porque depende de la red y de la protección anti-bots del sitio ISO.

## 10. Trazabilidad

| Elemento | Referencia |
|---|---|
| Issue | #11 — carga del catálogo inicial; #15 — contenido de fichas, relaciones y enlaces |
| Requisitos | RF-01 (agrupación), RF-02 (introducciones y fuentes), RF-03 (mapa), RF-04 (acceso oficial) |
| Modelo | REQ-01 §6.2 `norma`; DIS-01 §3.2 |
| Bloques de contenido | Plan integral §11: visión, marco y evaluación, perfiles, guías genéricas, servicios/ágil, sistemas |
| Implementación | `R__01_familia_iso29110.sql`, `R__02_catalogo_iso29110.sql`, `R__03_relaciones_iso29110.sql`, `V4__fichas_normas.sql` |
| Prueba | `MigracionInicialTest#cargaElCatalogoInicialConLasCatorcePartesDeLaGuia`, `CatalogoFichasTest`, `MigracionFichasActualizacionTest` |
| Registro de enlaces | `docs/testing/ENLACES-OFICIALES.md` (RF-04) |
| Contenido de listas | #20 usará la misma estrategia de migraciones repetibles |

## 11. Pendientes

- Completar los apartados e ítems de cada parte en #20; el catálogo no incluye listas todavía.
- Verificar en una revisión de interfaz que los enlaces abren la ficha oficial y que la etiqueta de acceso coincide con el dato (API y pantalla de ficha de #15, después de integrar #12).
- Revisión por muestreo, por otro integrante, de que el contenido principal no copia texto de las fichas ISO (criterio de RF-02).
- Confirmar con el documento la relación 29110-5-4 → 29110-5-1-2 (§8.2).
- Repetir `scripts/verificar-enlaces-oficiales.sh` antes de cada entrega y registrar el resultado.
- Decidir con Erick y Jonathan si se mantienen las ediciones retiradas de la Tabla 6 o se incorporan las ediciones 2025 de 29110-5-1-1 y 29110-5-1-2.
- Actualizar el tipo de acceso si cambian precios o condiciones del catálogo ISO antes de la entrega final.

## 12. Referencias

- Escuela Superior Politécnica del Ejército. (2026). *Guía de actividad práctica, proyecto final parcial 2*, Tabla 6 y secciones 4.2, 4.7 y 5.
- Grupo 1. (2026). *Plan integral de desarrollo del proyecto ISO-Guía 29110* (v1.0), sección 11.
- Organización Internacional de Normalización. (2026). *Catálogo en línea ISO*, fichas de las partes listadas en la sección 3. Consultas: 6 y 9 de diciembre de 2026.
- Caiza, C. (2026). *REQ-01 Especificación de requisitos y modelo de datos*. Repositorio `Tenkenoz/ISO-Guia-29110`.
