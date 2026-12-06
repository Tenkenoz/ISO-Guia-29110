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
| Fecha de verificación de fuentes | 6 de diciembre de 2026 |
| Estado | Borrador para revisión |

## Contenido

1. [Objetivo y alcance](#1-objetivo-y-alcance)
2. [Método de carga](#2-método-de-carga)
3. [Catálogo verificado](#3-catálogo-verificado)
4. [Clasificación por tipo](#4-clasificación-por-tipo)
5. [Vigencia de las ediciones](#5-vigencia-de-las-ediciones)
6. [Derechos de autor y acceso](#6-derechos-de-autor-y-acceso)
7. [Validación](#7-validación)
8. [Trazabilidad](#8-trazabilidad)
9. [Pendientes](#9-pendientes)
10. [Referencias](#10-referencias)

---

## 1. Objetivo y alcance

Cargar en la base de datos las catorce partes de la familia ISO/IEC 29110 exigidas por la Tabla 6 de la guía de la actividad, con código, título resumido, edición, tipo, audiencia, propósito, introducción propia, enlace oficial y tipo de acceso. Este catálogo habilita la biblioteca (RF-01), las fichas (RF-02), el mapa (RF-03) y el botón de acceso oficial (RF-04).

El contenido es de elaboración propia a partir de fuentes públicas: la guía de la actividad, el plan del proyecto y las fichas públicas del catálogo ISO. No se copian ni almacenan documentos protegidos; el sistema solo guarda metadatos, paráfrasis y enlaces oficiales.

## 2. Método de carga

| Elemento | Ubicación | Estrategia |
|---|---|---|
| Familia | `R__01_familia_iso29110.sql` | Migración repetible; `ON CONFLICT (nombre)` |
| Normas | `R__02_catalogo_iso29110.sql` | Migración repetible; `ON CONFLICT (codigo)` |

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
| 29110-5-1-1 | Guía del Perfil de Entrada | 2012 | ISO/IEC TR 29110-5-1-1:2012 — Management and engineering guide: Generic profile group, Entry profile | https://www.iso.org/standard/60389.html | VERIFICAR (retirada) |
| 29110-5-1-2 | Guía del Perfil Básico | 2011 | ISO/IEC TR 29110-5-1-2:2011 — Management and engineering guide: Generic profile group, Basic profile | https://www.iso.org/standard/51153.html | VERIFICAR (retirada) |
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
- Las partes 29110-5-1-1 y 29110-5-1-2 no muestran precio por estar retiradas y quedan como `VERIFICAR` hasta que el equipo decida si se actualizan a las ediciones 2025.
- Las introducciones son paráfrasis propia. No se reproducen tablas, definiciones ni fragmentos de las normas.

## 7. Validación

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

## 8. Trazabilidad

| Elemento | Referencia |
|---|---|
| Issue | #11 — carga del catálogo inicial |
| Requisitos | RF-01 (agrupación), RF-02 (introducciones y fuentes), RF-03 (mapa), RF-04 (acceso oficial) |
| Modelo | REQ-01 §6.2 `norma`; DIS-01 §3.2 |
| Bloques de contenido | Plan integral §11: visión, marco y evaluación, perfiles, guías genéricas, servicios/ágil, sistemas |
| Implementación | `R__01_familia_iso29110.sql`, `R__02_catalogo_iso29110.sql` |
| Prueba | `MigracionInicialTest#cargaElCatalogoInicialConLasCatorcePartesDeLaGuia` |
| Contenido de listas | #20 usará la misma estrategia de migraciones repetibles |

## 9. Pendientes

- Completar los apartados e ítems de cada parte en #20; el catálogo no incluye listas todavía.
- Verificar en una revisión de interfaz que los enlaces abren la ficha oficial y que la etiqueta de acceso coincide con el dato.
- Decidir con Erick y Jonathan si se mantienen las ediciones retiradas de la Tabla 6 o se incorporan las ediciones 2025 de 29110-5-1-1 y 29110-5-1-2.
- Actualizar el tipo de acceso si cambian precios o condiciones del catálogo ISO antes de la entrega final.

## 10. Referencias

- Escuela Superior Politécnica del Ejército. (2026). *Guía de actividad práctica, proyecto final parcial 2*, Tabla 6 y secciones 4.2, 4.7 y 5.
- Grupo 1. (2026). *Plan integral de desarrollo del proyecto ISO-Guía 29110* (v1.0), sección 11.
- Organización Internacional de Normalización. (2026). *Catálogo en línea ISO*, fichas de las partes listadas en la sección 3. Consulta: 6 de diciembre de 2026.
- Caiza, C. (2026). *REQ-01 Especificación de requisitos y modelo de datos*. Repositorio `Tenkenoz/ISO-Guia-29110`.
