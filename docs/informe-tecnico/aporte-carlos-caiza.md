# Aporte de Carlos Caiza al informe técnico final

| Campo | Detalle |
|---|---|
| Autor | Carlos Caiza |
| Issue | [#15](https://github.com/Tenkenoz/ISO-Guia-29110/issues/15): fichas, enlaces, historial y manual técnico |
| Destino | Informe técnico final en PDF (APA 7), consolidado por Erick Obando en [#17](https://github.com/Tenkenoz/ISO-Guia-29110/issues/17) |
| Rama | `docs/carlos-s3-arquitectura-informe` |
| Versión verificada | `develop` en `9e9a012` (12 de diciembre de 2026) |
| Estado | Borrador para revisión. La declaración de uso de IA (§8) la completa el autor. |

Este documento reúne el material de Carlos para el informe técnico. La guía de la actividad (§8, entregable 3) pide que el informe contenga introducción, requisitos, arquitectura, modelo de datos, justificación tecnológica y pruebas. Cada sección de este aporte corresponde a una de ellas y está redactada para copiarse al informe. Las cifras salen del repositorio en la versión indicada y de los registros de verificación enlazados; no se incluyen horas ni aprobaciones que no constan.

## Contenido

1. [Requisitos a cargo](#1-requisitos-a-cargo)
2. [Arquitectura](#2-arquitectura)
3. [Modelo de datos y diccionario](#3-modelo-de-datos-y-diccionario)
4. [Justificación tecnológica](#4-justificación-tecnológica)
5. [Pruebas y resultados propios](#5-pruebas-y-resultados-propios)
6. [Limitaciones](#6-limitaciones)
7. [Guion para la demostración](#7-guion-para-la-demostración)
8. [Declaración de uso de inteligencia artificial](#8-declaración-de-uso-de-inteligencia-artificial)
9. [Referencias](#9-referencias)

---

## 1. Requisitos a cargo

Los requisitos y sus criterios de aceptación están en [REQ-01](../evidencias-iso29110/REQ-01-requisitos-y-modelo-datos.md). Carlos fue responsable de los siguientes:

| Requisito | Qué se implementó | Integración | Verificación | Estado |
|---|---|---|---|---|
| RF-02 Ficha de cada parte (M2) | Ficha de las 14 partes de la Tabla 6 con propósito, audiencia, introducción, contenido principal, fuente citada en APA 7 y relaciones en ambos sentidos | PR #43 (catálogo), #53 (datos de ficha, fuentes y relaciones), #59 (API), #60 (pantalla) | `CatalogoFichasTest`, `StandardDetailApiTest`, `StandardPartPage.test.tsx` y prueba de navegador 17/17 | Implementado e integrado. Falta la revisión por muestreo de otro integrante que pide el criterio de aceptación. |
| RF-04 Acceso al documento oficial (M3) | Botón a la ficha oficial del catálogo ISO con tipo de acceso visible (Gratuito, De pago o Verificar) y fecha de la última verificación | PR #43, #53, #59, #60 | Script `verificar-enlaces-oficiales.sh`: 14 de 14 enlaces correctos el 9 de diciembre de 2026 ([registro](../testing/ENLACES-OFICIALES.md)) | Implementado e integrado. La verificación independiente de los enlaces la hace Erick en #17. |
| RF-14 Historial y comparación (M5) | Historial por organización, norma, evaluador y fecha; comparación de dos evaluaciones con diferencia de porcentaje y de estado; finalizar con resultado congelado y reabrir con motivo auditado | PR #61; paginación y ajustes de revisión en PR #62 (en revisión) | `HistoryPostgresIntegrationTest`, `FechasEcuadorTest`, `HistoryPage.test.tsx` y prueba de navegador 24/24 | Implementado e integrado; ajustes en revisión. |
| RNF-02 Persistencia | Esquema con integridad referencial y migraciones versionadas; evaluaciones finalizadas que no cambian si cambia el checklist | PR #42 (esquema), #53, #61 | Datos conservados tras `down`/`up` y tras respaldo y restauración (MT-01 §15.1) | Verificado en el equipo del autor. Las evidencias adjuntas corresponden a #16. |
| RNF-06 Portabilidad | Manual técnico MT-01 con instalación en Docker, ejecución nativa, respaldo, actualización y solución de errores | PR #52; actualización del Sprint 3 en PR #63 (en revisión) | Instalación limpia y actualización desde el Sprint 2 en el equipo del autor (MT-01 §15.1) | Falta la instalación en un equipo distinto (MT-01 §15.2), a cargo de Erick en #17. |

## 2. Arquitectura

*Texto propuesto para el informe:*

ISO-Guía 29110 es una aplicación web de tres capas. La capa de presentación es una aplicación React que se ejecuta en el navegador y que Nginx sirve como archivos estáticos. La capa de lógica de negocio es una API REST construida con Spring Boot. Concentra la autenticación, los permisos por rol, las reglas de las evaluaciones y la fórmula de cumplimiento. La capa de datos es una base PostgreSQL cuyo esquema se crea y actualiza con migraciones Flyway. El contenido de las normas (familia, partes, relaciones, apartados e ítems) también vive en la base de datos, en tablas propias. Así puede revisarse y ampliarse con otras familias de normas sin modificar el código.

Dentro del backend, cada módulo sigue la misma división: controlador, servicio y repositorio. Los módulos son autenticación, catálogo, organizaciones, evaluaciones y reportes. La fórmula `100 × (C + 0,5 × P) / (T − NA)` y los umbrales de estado están en una sola clase (`MetricsCalculator`), que usan las métricas, el tablero, el historial, los reportes y el cierre de una evaluación. Una evaluación en curso calcula su resultado en vivo; al finalizarla, el resultado se guarda como instantánea, y reabrirla exige un motivo que queda auditado.

La seguridad se decide en el servidor: token JWT en cada petición, token de renovación en una cookie `HttpOnly`, contraseñas con BCrypt y rechazo por defecto de toda ruta no declarada. La instalación de referencia usa Docker Compose con tres servicios (frontend, backend y base de datos) y volúmenes persistentes.

*Figuras disponibles* (en `docs/evidencias-iso29110/diagramas/`):

| Figura | Archivo | Sección de ARQ-01 |
|---|---|---|
| Diagrama de contexto | `diagrama-contexto.png` | §1.2 |
| Arquitectura por capas | `diagrama-capas.png` | §2.3 |
| Módulos de frontend y backend | `diagrama-modulos.png` | §3.2 |
| Ciclo de vida de una evaluación | `diagrama-ciclo-evaluacion.png` | §5 |
| Despliegue con Docker Compose | `diagrama-despliegue.png` | §6 |

El detalle (módulos con sus rutas, tabla de permisos por rol confirmada en el código y cambios respecto de la línea base del Sprint 1) está en [ARQ-01 v2.0](../evidencias-iso29110/ARQ-01-arquitectura.md).

## 3. Modelo de datos y diccionario

*Texto propuesto para el informe:*

El modelo físico tiene doce tablas, creadas por cinco migraciones versionadas:

| Migración | Tablas | Propósito |
|---|---|---|
| V1 | `familia`, `norma`, `relacion_norma`, `apartado`, `item_verificacion`, `usuario`, `organizacion`, `evaluacion`, `respuesta`, `evidencia` | Esquema inicial |
| V2 | `token_refresco` | Tokens de renovación de la sesión |
| V3 | — | Ajustes de `organizacion`: longitud del nombre, control de versión e índices de búsqueda |
| V4 | — | Código de familia, columnas de ficha y de fuente en `norma`, y descripción y tipos de relación |
| V5 | `evaluacion_reapertura` | Auditoría de reaperturas |

El contenido de la familia ISO/IEC 29110 se carga con scripts repetibles: 1 familia, 14 normas y 19 relaciones. Las reglas de integridad están en la propia base: claves foráneas, unicidad de una respuesta por evaluación e ítem, y valores de respuesta limitados a Cumple, Parcial, No cumple y No aplica. Las columnas de resultado de `evaluacion` (`porcentaje`, `estado` y contadores) solo se escriben al finalizar.

El diccionario de datos completo, con cada columna, tipo, restricción e índice, y el diagrama entidad-relación están en [DIS-01](../evidencias-iso29110/DIS-01-modelo-fisico.md) §3 y §3.0. La tabla `token_refresco` pertenece al módulo de autenticación y se documenta en `docs/api/`.

## 4. Justificación tecnológica

*Texto propuesto para el informe:*

La pila se eligió por tres criterios del plan: que el equipo pudiera aprenderla en el plazo, que permitiera probar automáticamente el cálculo de cumplimiento y que se instalara en otro equipo siguiendo el manual técnico (Jaguaco, 2026).

- **React** (Meta Open Source, s. f.) organiza la interfaz en componentes reutilizables (ficha, tablero, historial) y cuenta con Testing Library para probar las pantallas como las usa una persona.
- **Spring Boot** (Spring, s. f.) ofrece en un solo marco la API REST, la seguridad por roles, el acceso a datos y la integración con Flyway. Java 21 es una versión con soporte a largo plazo (LTS).
- **PostgreSQL** (The PostgreSQL Global Development Group, s. f.) aporta integridad referencial entre normas, ítems, evaluaciones y respuestas, lo que exige RNF-02. Además, las pruebas del backend corren contra el mismo motor gracias a Testcontainers (Testcontainers, s. f.).
- **Flyway** (Redgate Software, s. f.) versiona el esquema y el contenido en Git. Una base nueva y una base del Sprint 2 actualizada llegan al mismo esquema, lo que se comprobó al instalar (MT-01 §13.1).
- **JWT** (Jones et al., 2015) permite validar el rol en cada petición sin guardar sesiones en el servidor. El token de renovación se guarda solo como hash y rota en cada uso.
- **PDFBox y Apache POI** generan los reportes PDF y XLSX dentro del backend, a partir del mismo cálculo que muestra el tablero, sin servicios externos.
- **Docker Compose** (Docker, s. f.) reduce la instalación a configurar un archivo `.env` y ejecutar un comando, y separa los servicios con volúmenes persistentes.

Los errores de la API siguen el formato estándar de detalle de problemas HTTP (Nottingham et al., 2023), lo que permite a la interfaz mostrar mensajes coherentes.

## 5. Pruebas y resultados propios

### 5.1 Pruebas automatizadas

Métodos de prueba de los módulos de Carlos en `develop` `9e9a012`. El backend se prueba contra PostgreSQL real con Testcontainers.

| Área | Clase o archivo | Métodos | Qué comprueba |
|---|---|---|---|
| Esquema | `MigracionInicialTest` | 8 | Esquema inicial, migración de autenticación, restricciones y carga de las 14 partes |
| Esquema | `MigracionFichasActualizacionTest` | 2 | Actualizar a V4 una base con datos previos sin perderlos |
| Catálogo | `CatalogoFichasTest` | 9 | Las 14 fichas tienen todos sus campos, cita y enlace verificado |
| Catálogo | `CatalogRepositoryTest` | 5 | Campos del contrato, relaciones en ambos sentidos y normas inactivas fuera del catálogo |
| Ficha (API) | `StandardDetailApiTest` | 8 | Ficha de las 14 partes, relaciones en ambos sentidos, 404 |
| Historial | `HistoryPostgresIntegrationTest` | 5 | Finalizar y congelar, reabrir con motivo, filtros por día de Ecuador, permisos, comparación (400/403/404) |
| Fechas | `FechasEcuadorTest` | 3 | Cambio de día en hora de Ecuador |
| Ficha (pantalla) | `StandardPartPage.test.tsx` | 6 | Contenido, botón oficial, tipo de acceso, error y reintento |
| Historial (pantalla) | `HistoryPage.test.tsx` | 6 | Filtros, selección y comparación |
| Fechas (pantalla) | `fechas.test.ts` | 3 | Formato `dd/MM/yyyy HH:mm` en hora de Ecuador |

El PR #62, en revisión, agrega 4 casos al historial: paginación, evaluación sin ítems aplicables, datos parciales de versiones anteriores y desglose congelado. También agrega 3 pruebas de pantalla.

En la revisión de integración de #60 y #61, la suite completa de `develop` dio 98 pruebas del backend y 119 del frontend aprobadas. Lint sin errores, compilación correcta e integración continua exitosa (comentario de Erick Obando en #15, 12 de diciembre de 2026).

### 5.2 Pruebas en navegador

Scripts de Playwright contra la aplicación en ejecución, con evidencia en [`docs/testing/evidence/s3-carlos/`](../testing/evidence/s3-carlos/):

| Prueba | Resultado | Evidencia |
|---|---|---|
| Ficha y botón oficial en escritorio y móvil | 17/17 | `ficha-ui.json`, `ficha-desktop.png`, `ficha-mobile.png` |
| Historial: finalizar, cambio de checklist, comparar, reabrir y volver a finalizar, vista móvil | 24/24 | `historial-ui.json`, `historial-desktop.png`, `historial-finalizada.png`, `historial-mobile.png` |

### 5.3 Instalación

Ejecución del 12 de diciembre de 2026 en el equipo del autor (MT-01 §15.1):

- Clon nuevo desde GitHub.
- Actualización de una instalación del Sprint 2 (`main` en `8c57750`) a `develop` sin pérdida de datos.
- Instalación limpia con las once comprobaciones V-01 a V-11 aprobadas.
- Reportes PDF y XLSX generados dentro de la imagen Docker.
- Respaldo y restauración con datos idénticos.
- Tiempos: construcción sin caché, 2 min 5 s; arranque limpio, 28 s.

## 6. Limitaciones

- **Checklist de demostración.** Las evaluaciones se probaron con el checklist sintético del perfil `demo` (1 apartado y 4 ítems, no normativos). El checklist normativo corresponde a #20; los porcentajes obtenidos hasta ahora solo validan el cálculo, no el cumplimiento de una organización real.
- **Contenido de las fichas.** Las fichas se redactaron con paráfrasis propia a partir de los resúmenes públicos del catálogo ISO, sin acceso al texto completo de las normas de pago. Sirven como guía de orientación, no como sustituto de la norma.
- **Partes retiradas.** ISO/IEC TR 29110-5-1-1:2012 y 29110-5-1-2:2011 aparecen como retiradas en el catálogo ISO. Se conservan por la Tabla 6 de la guía, con acceso «Verificar».
- **Enlaces.** La última verificación automática es del 9 de diciembre de 2026. El sitio ISO bloquea a veces las peticiones automáticas (403), por lo que la verificación independiente se hace desde el navegador en #17.
- **Historial.** Si un ítem se responde y luego se desactiva antes de finalizar, aparece en el desglose pero no en los totales congelados. Este caso está documentado en el PR #62.
- **Perfil de demostración.** Una base que arrancó con el perfil `demo` no puede volver a arrancar sin él (MT-01 O-05, pendiente de decisión del equipo).
- **Registro de arranque.** Spring Boot imprime una contraseña generada que no se usa (MT-01 O-02); se propone corregirlo en la tarea de seguridad.
- **Portabilidad.** La instalación en un equipo distinto (RNF-06) aún no se ha ejecutado.

## 7. Guion para la demostración

Parte de Carlos en la exposición de diez minutos (fichas, acceso, historial e instalación), unos dos minutos y medio:

1. **Biblioteca → ficha** de 29110-5-1-2: propósito, audiencia, contenido, fuente APA y relaciones; navegar a una parte relacionada.
2. **Botón oficial:** abre la ficha del catálogo ISO; señalar el tipo de acceso y la fecha de verificación.
3. **Historial:** filtrar por organización y norma; comparar dos evaluaciones finalizadas y explicar la diferencia de porcentaje y de estado.
4. **Reabrir** una evaluación con motivo y mostrar que la anterior queda registrada.
5. **Instalación:** mostrar `docker compose ps` con los tres servicios saludables y mencionar el manual técnico.

## 8. Declaración de uso de inteligencia artificial

**Pendiente: la redacta Carlos Caiza.** La guía de la actividad (§10) exige declarar en el informe si se usaron herramientas de inteligencia artificial e indicar en qué partes se emplearon.

## 9. Referencias

Fuentes de las fichas (citas registradas en la columna `fuente_cita` del catálogo):

- International Organization for Standardization & International Electrotechnical Commission. (2011). *Software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 5-1-2: Management and engineering guide: Generic profile group: Basic profile* (ISO/IEC TR 29110-5-1-2:2011). https://www.iso.org/standard/51153.html
- International Organization for Standardization & International Electrotechnical Commission. (2012). *Software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 5-1-1: Management and engineering guide: Generic profile group: Entry profile* (ISO/IEC TR 29110-5-1-1:2012). https://www.iso.org/standard/60389.html
- International Organization for Standardization & International Electrotechnical Commission. (2014). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 5-6-2: Systems engineering — Management and engineering guide: Generic profile group: Basic profile* (ISO/IEC TR 29110-5-6-2:2014). https://www.iso.org/standard/63371.html
- International Organization for Standardization & International Electrotechnical Commission. (2015a). *Software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 2-1: Framework and taxonomy* (ISO/IEC 29110-2-1:2015). https://www.iso.org/standard/62712.html
- International Organization for Standardization & International Electrotechnical Commission. (2015b). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 5-6-1: Systems engineering — Management and engineering guide: Generic profile group: Entry profile* (ISO/IEC TR 29110-5-6-1:2015). https://www.iso.org/standard/66342.html
- International Organization for Standardization & International Electrotechnical Commission. (2017). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 5-1-3: Software engineering — Management and engineering guide: Generic profile group — Intermediate profile* (ISO/IEC TR 29110-5-1-3:2017). https://www.iso.org/standard/69603.html
- International Organization for Standardization & International Electrotechnical Commission. (2018a). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 3-2: Conformity certification scheme* (ISO/IEC 29110-3-2:2018). https://www.iso.org/standard/62732.html
- International Organization for Standardization & International Electrotechnical Commission. (2018b). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 4-1: Software engineering - Profile specifications: Generic profile group* (ISO/IEC 29110-4-1:2018). https://www.iso.org/standard/67223.html
- International Organization for Standardization & International Electrotechnical Commission. (2018c). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 5-1-4: Software engineering: Management and engineering guidelines: Generic profile group: Advanced profile* (ISO/IEC TR 29110-5-1-4:2018). https://www.iso.org/standard/72898.html
- International Organization for Standardization & International Electrotechnical Commission. (2018d). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 5-3: Service delivery guidelines* (ISO/IEC TR 29110-5-3:2018). https://www.iso.org/standard/69049.html
- International Organization for Standardization & International Electrotechnical Commission. (2020). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 3-1: Process assessment guidelines* (ISO/IEC TR 29110-3-1:2020). https://www.iso.org/standard/71951.html
- International Organization for Standardization & International Electrotechnical Commission. (2024a). *Systems and software engineering — Lifecycle profiles for very small entities (VSEs) — Part 1-1: Overview* (ISO/IEC 29110-1-1:2024). https://www.iso.org/standard/85337.html
- International Organization for Standardization & International Electrotechnical Commission. (2024b). *Systems and software engineering — Lifecycle profiles for Very Small Entities (VSEs) — Part 1-2: Vocabulary* (ISO/IEC 29110-1-2:2024). https://www.iso.org/standard/85338.html
- International Organization for Standardization & International Electrotechnical Commission. (2025). *Systems and software engineering — Life cycle profiles for very small entities (VSEs) — Part 5-4: Agile software development guidelines* (ISO/IEC 29110-5-4:2025). https://www.iso.org/standard/82668.html

Tecnología:

- Docker. (s. f.). *Docker Compose*. https://docs.docker.com/compose/
- Jones, M., Bradley, J., & Sakimura, N. (2015). *JSON Web Token (JWT)* (RFC 7519). Internet Engineering Task Force. https://doi.org/10.17487/RFC7519
- Meta Open Source. (s. f.). *React*. https://react.dev/
- Nottingham, M., Wilde, E., & Dalal, S. (2023). *Problem details for HTTP APIs* (RFC 9457). Internet Engineering Task Force. https://doi.org/10.17487/RFC9457
- Redgate Software. (s. f.). *Flyway documentation*. https://documentation.red-gate.com/flyway
- Spring. (s. f.). *Spring Boot reference documentation*. https://docs.spring.io/spring-boot/
- Testcontainers. (s. f.). *Testcontainers for Java*. https://java.testcontainers.org/
- The PostgreSQL Global Development Group. (s. f.). *PostgreSQL 16 documentation*. https://www.postgresql.org/docs/16/

Documentos del proyecto:

- Caiza, C. (2026a). *DIS-01 Diseño físico de la base de datos*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Caiza, C. (2026b). *MT-01 Manual técnico de instalación*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Caiza, C. (2026c). *REQ-01 Especificación de requisitos y modelo de datos*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Jaguaco, J. (2026). *ARQ-01 Arquitectura* (v1.0; v2.0 actualizada por C. Caiza). Repositorio `Tenkenoz/ISO-Guia-29110`.
