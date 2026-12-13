# Informe técnico de integración — ISO-Guía 29110

Erick Obando, Carlos Caiza, Sebastián Lasso y Jonathan Jaguaco

Universidad de las Fuerzas Armadas ESPE — Ingeniería de Software

Aseguramiento de la Calidad del Software

13 de diciembre de 2026

Estado: base técnica publicada en main `b00a7b6` con V11; ampliación de checklists `9441b38` en revisión mediante PR #72. No se confunde la ampliación probada localmente con una versión ya desplegada.

## Resumen

ISO-Guía 29110 implementa una biblioteca de normas, organizaciones, evaluaciones mediante respuestas C/P/NC/NA, evidencias, acciones de mejora, métricas, historial, reportes PDF/XLSX y administración por roles. La candidata combina las entregas funcionales del equipo y corrige defectos de integración reproducidos. La verificación central ejecutada comprende 125 pruebas backend, 140 frontend y 36 comprobaciones HTTP/navegador con PostgreSQL real. Estos resultados no acreditan conformidad ISO ni sustituyen la validación por otra persona, la instalación en otro equipo físico y la revisión independiente de los PR.

Palabras clave: ISO/IEC 29110, trazabilidad, pruebas de integración, control de acceso, evaluación de software.

## 1. Introducción, objetivo y alcance

El objetivo técnico es conservar un flujo completo desde la consulta de una norma hasta un resultado verificable de evaluación y sus evidencias. El proyecto separa la ingeniería de la plataforma de la validez del contenido normativo. La ampliación probada contiene catorce fichas y 78 ítems académicos trazables: trece filas de Tabla 7 del Perfil Básico y cinco controles de preparación por cada una de las otras trece partes. Las fuentes disponibles son la guía docente y fichas públicas; esta cobertura no equivale a todas las tareas del texto íntegro ISO ni a validación normativa independiente. Los fixtures anteriores se conservan inactivos para no mezclarlos con las nuevas evaluaciones.

El alcance vigente de Erick se registra en la issue #17: además de métricas, tablero y reportes, concentra los pendientes transferidos de Carlos y Sebastián, la regresión transversal y la aceptación final. Las issues #15 y #16 fueron cerradas administrativamente por transferencia de alcance; ese cierre no prueba que todos sus requisitos hayan sido aceptados.

## 2. Requisitos y criterios de aceptación

La línea base REQ-01 (Equipo ISO-Guía 29110, 2026) define RF-01 a RF-15 y RNF-01 a RNF-07. Se sintetiza a continuación, conservando la diferencia entre implementación comprobada y aceptación pendiente. La matriz final de entrega vincula cada requisito con su evidencia; el aporte de Carlos Caiza fundamenta la ficha, el historial y la persistencia.

- **RF-01 a RF-04, biblioteca, mapa, fichas y acceso:** consultar las catorce partes, navegar sus relaciones y mostrar propósito, audiencia, contenido, fuente y condición de acceso. La función está integrada; siguen pendientes el muestreo independiente del contenido y la disponibilidad directa de las fuentes oficiales. La corroboración indexada no sustituye esa comprobación.
- **RF-05, organizaciones:** crear, editar y consultar organizaciones con nombre obligatorio, número de personas positivo y perfil válido. Los casos de API y el recorrido integrado aportan verificación local.
- **RF-06 a RF-08, checklist y evidencias:** conservar la jerarquía, una respuesta C/P/NC/NA por ítem y evaluación, observación, responsable y archivos o enlaces autorizados. La carga y la mecánica se probaron sobre las catorce partes, con trece ítems del ejemplo obligatorio y cinco por otra parte. RF-06 cuenta con cobertura académica estructural; la revisión normativa de todas las tareas del Perfil Básico sigue siendo un criterio distinto y no se autoacredita por marcar una fila VALIDADO.
- **RF-09 a RF-11, métricas y tablero:** aplicar una única fórmula en el servidor, respetar límites de estado y mostrar desagregados y filtros. Las pruebas cubren casos parciales, ausencia de respuestas y ausencia de ítems aplicables.
- **RF-12 a RF-14, brechas, reportes e historial:** consultar acciones de P/NC, exportar PDF/XLSX y comparar evaluaciones. Se verificaron permisos, conservación de acciones y membresía del cierre V10; el contenido de prueba es sintético, no una evaluación normativa aceptada.
- **RF-15, administración:** reservar modificaciones de contenido y usuarios al administrador y registrar auditoría. Se comprueban 401/403 y operaciones autorizadas.
- **RNF-01, RNF-02 y RNF-03:** usabilidad, persistencia y seguridad. Hay medición local de dos clics desde ficha con sesión y organización previas, reinicio real con conservación de datos y pruebas de rol/propietario; no equivalen a una auditoría completa ni a la tarea de un usuario nuevo sin preparación.
- **RNF-04 y RNF-06:** carga de ficha/checklist en menos de dos segundos en laboratorio con el contenido exigido e instalación en otro equipo físico. Ambos criterios externos permanecen pendientes.
- **RNF-05 y RNF-07:** código y documentación versionados, mantenibilidad, teclado, foco y contraste. Hay pruebas y revisión local de componentes; no se declara certificación de accesibilidad ni aceptación documental por otra persona.

## 3. Arquitectura y seguridad

El frontend utiliza React, TypeScript y Vite. El backend Spring Boot utiliza Java 21 y PostgreSQL 16; Flyway controla las migraciones. El despliegue define PostgreSQL, backend y Nginx sin privilegios. La SPA accede a `/api/v1` a través del proxy del mismo origen. En local puede usarse filesystem fuera del web root. La publicación gratuita añade V11 y `EVIDENCE_STORAGE_MODE=database`: los bytes se conservan en PostgreSQL para no depender del disco efímero del contenedor. Ambos modos mantienen descarga autorizada y el límite de diez MiB.

Los roles administrador, evaluador y consultor se comprueban en el servidor. El evaluador opera sus evaluaciones; el administrador tiene funciones de mantenimiento; el consultor solo accede a la lectura autorizada y no exporta reportes. Los access tokens se mantienen en memoria y la sesión utiliza refresh cookie. Las contraseñas se almacenan con BCrypt; los secretos de ejecución no se versionan.

La administración añade familias, normas, apartados, ítems, usuarios/roles y auditoría. El backend valida permisos con reglas de seguridad y anotaciones de método. La migración V9 incorpora metadatos administrativos y auditoría. V10 almacena los ítems exactos que formaron parte de cada cierre de evaluación.

## 4. Modelo de datos y evolución hasta V11

El esquema de aplicación contiene **16 tablas**, creadas o modificadas por **once migraciones versionadas, V1–V11**; el conteo excluye la tabla interna de historial de Flyway. Se actualiza así el inventario V1–V5 del aporte de Carlos. REQ-01 §6.4 explica las relaciones de la línea base y DIS-01 el diccionario físico; las migraciones son la fuente ejecutable para las ampliaciones siguientes.

- **V1:** `familia`, `norma`, `relacion_norma`, `apartado`, `item_verificacion`, `usuario`, `organizacion`, `evaluacion`, `respuesta` y `evidencia`: catálogo, actores y evaluación.
- **V2:** `token_refresco`: renovación de autenticación.
- **V3–V4:** sin tablas nuevas; ajustes de organización y metadatos de ficha, citas y relaciones.
- **V5:** `evaluacion_reapertura`: motivo y resultado anterior de una reapertura.
- **V6:** sin tablas nuevas; metadatos de evidencia y responsable.
- **V7:** `accion_mejora` y `accion_mejora_historial`: acción estructurada e historial de eventos.
- **V8:** sin tablas nuevas; trazabilidad de ítems hacia proceso, actividad, tarea y fuente.
- **V9:** `administracion_auditoria`, además de orden y descripción administrativos.
- **V10:** `evaluacion_item_congelado`: clave primaria compuesta por evaluación e ítem, ambas claves foráneas; conserva exactamente los ítems que contaron en el cierre.
- **V11:** sin tabla nueva; `evidencia.contenido BYTEA` permite persistir archivos en PostgreSQL. `R__04_checklists_normativos.sql` amplía datos del catálogo, no añade una tabla ni se cuenta como migración versionada.

### Relaciones y justificación del modelo

Una familia agrupa normas; cada norma contiene apartados y cada apartado, ítems. La relación entre normas se representa mediante una tabla asociativa con origen y destino. Una evaluación pertenece a una organización, una norma y un evaluador. `respuesta` vincula evaluación e ítem con unicidad de esa pareja y valores restringidos a C/P/NC/NA; cada respuesta admite varias evidencias y como máximo una acción estructurada, con varios eventos de historial.

La separación entre catálogo y evaluación evita duplicar fichas por organización y permite ampliar el contenido sin recompilar. Las claves foráneas impiden respuestas huérfanas; las bajas lógicas conservan referencias históricas. El resultado congelado y la membresía V10 evitan recalcular un cierre usando el catálogo activo actual. No se congela todo el texto del catálogo y no se reconstruyen cierres históricos ambiguos.

La Figura 1 adapta las relaciones de REQ-01 §6.4 al núcleo de evaluación V10. Las flechas van del padre al hijo y sus rótulos indican cuántos hijos admite cada padre; se omiten atributos para preservar legibilidad. Las tablas auxiliares se explican después de la figura.

![Modelo entidad-relación del núcleo de catálogo y evaluación, actualizado a V10. Elaboración de integración basada en REQ-01 y las migraciones SQL.](modelo-er-v10.png)

`usuario` se vincula además con tokens de refresco, responsables de respuesta/evidencia/acción y autores de eventos. `evaluacion_reapertura` registra eventos por evaluación; `accion_mejora_historial`, eventos por acción. `administracion_auditoria` conserva identificadores de actor y recurso sin clave foránea al actor, según V9; no se presenta esa referencia como una restricción SQL. Estas tablas completan el inventario de 16 tablas, sin confundir auditoría con contenido del checklist.

## 5. Justificación tecnológica

La elección se fundamenta en la separación de responsabilidades de ARQ-01, las restricciones de REQ-01 y el material técnico de Carlos Caiza (2026). No se atribuyen comparativas de rendimiento ni evaluaciones de alternativas que el equipo no haya ejecutado.

- **React y TypeScript:** separan ficha, evaluación, tablero y administración en componentes y contratos tipados; Testing Library permite comprobar estados y operaciones de pantalla. Vite produce los recursos que sirve Nginx.
- **Spring Boot y Java 21:** reúnen la API REST, validación, transacciones y seguridad del servidor. La fórmula queda en `MetricsCalculator` y no se duplica en el cliente; las pruebas pueden verificar reglas sin depender de la interfaz.
- **PostgreSQL 16:** el modelo relacional requiere claves foráneas, unicidad y transacciones para conservar evaluaciones, respuestas y evidencias. Testcontainers permite probar las migraciones y el historial con el mismo motor, además de los casos H2.
- **Flyway:** las migraciones versionadas hacen explícita la evolución V1–V11 y permiten revisar cambios de esquema junto al código. Las pruebas de migración verifican tanto creación como actualización; no se editan migraciones ya aplicadas.
- **JWT, cookie de renovación y BCrypt:** el token de acceso acompaña las peticiones, la renovación usa cookie HttpOnly y las contraseñas se almacenan como hash. El servidor recarga el usuario para aplicar cambios de rol o baja; usar JWT no sustituye la autorización por propietario.
- **PDFBox y Apache POI:** generan PDF y XLSX dentro del backend con el mismo resultado que consume el tablero, sin enviar la evaluación a servicios externos.
- **Docker Compose y Nginx:** separan base, backend y frontend, mantienen volúmenes y un proxy de mismo origen. Esta configuración facilita reproducir el entorno, pero no acredita la instalación externa todavía pendiente de RNF-06.

Las fuentes de esta justificación son el código, los manifiestos y los documentos internos disponibles. Las referencias tecnológicas externas recopiladas por Carlos permanecen en su aporte; no se presentan como una nueva consulta realizada durante esta corrección documental.

## 6. Reglas de métricas y conservación de resultados

El porcentaje se calcula en el servidor como ((C + 0,5 × P) / (T − NA)) × 100. Una evaluación sin respuestas tiene porcentaje cero y estado No iniciado. Cuando todos los ítems son NA, el porcentaje es nulo y el estado distingue que no existen ítems aplicables. El frontend no implementa una fórmula alternativa.

Al finalizar se exige responder los ítems activos y se conservan los conteos y el resultado. V10 registra además su membresía exacta. Así, desactivar un ítem, reabrir y volver a finalizar no permite que una respuesta antigua excluida reaparezca en el desglose. Una desactivación posterior al nuevo cierre tampoco selecciona arbitrariamente otra respuesta para completar los conteos.

El relleno histórico de V10 solo se aplica cuando todas las respuestas y sus conteos C/P/NC/NA coinciden con el resultado congelado. Los registros anteriores con respuestas sobrantes no tienen membresía inferible; se conserva esa limitación y no se fabrica su historia. La membresía no constituye una copia inmutable de todo el texto del catálogo.

## 7. Método y resultados de verificación

La ejecución central se realizó en el equipo local de desarrollo, con JDK 21 completo, Docker, PostgreSQL 16, JAR empaquetado y Chromium. No se presenta este entorno como un segundo equipo físico ni como el laboratorio externo exigido por RNF-04.

- Backend: `./mvnw -B clean verify`, 125 pruebas; cero fallos, errores u omitidas, a partir de los XML Surefire. Incluye PostgreSQL/Testcontainers y migraciones.
- Frontend: 140 pruebas en 13 archivos; lint sin errores y con advertencias; TypeScript y build de producción correctos.
- Integración: 36 comprobaciones reales sobre API y navegador. Se verificaron roles, C/P/NC/NA, métricas, creación de evidencias y acciones por API, archivo UTF-8, conservación del responsable, descarga, reinicio del backend, persistencia, PDF y XLSX mediante parsers independientes, administración y navegación.
- RNF-01 local: dos clics instrumentados desde una ficha hasta una respuesta guardada por HTTP, partiendo de una sesión y una organización existentes. No incluye registro ni autenticación.
- Responsive: las cinco pestañas administrativas se probaron a 390 px con desplazamiento local de tablas y sin ensanchar la página. La prueba independiente de PR #66 registra cinco comprobaciones.
- Contratos: tres documentos OpenAPI validados; la validación estructural no prueba por sí sola la semántica de todas las rutas.
- Documentación: manual técnico fuente/PDF sincronizado y manual de usuario con cuatro capturas reales; prueba automatizada de incrustación de imágenes en PDF.

Las 220 muestras se recogieron en 80f0e2e antes del endurecimiento de reaplicación de 9441b38; la carga inicial es la misma. Se recogieron además 220 muestras reales: dos ciclos de diez cargas frías y treinta calientes por pantalla y treinta llamadas a cada API. En el primer ciclo, p95 de ficha fría/caliente: 572,43/172,77 ms; checklist frío/caliente: 1479,65/320,57 ms; API ficha/checklist: 5,32/2,32 ms. Son mediciones locales de Chromium/Vite con dataset académico de trece ítems del Perfil Básico; no son una validación del laboratorio ni tiempos del hosting público. Los datos brutos y el entorno quedan en `docs/testing/evidence/s3-checklists/`.

Los escáneres del CI y sus resultados deben consultarse en el SHA de cada PR. No se afirma cero vulnerabilidades. El XLSX continúa generando una advertencia de estilo predeterminado al abrirse con openpyxl, aunque el archivo se abre y su contenido se verifica.

## 8. Defectos reproducidos y correcciones

1. Administración mezclaba el producto esperado con la evidencia esperada. La regresión devolvió Plan del proyecto cuando esperaba Acta de revisión. Se separaron los campos y se preserva el producto existente.
2. La tabla administrativa de normas ensanchaba la página móvil. Se corrigieron el mínimo intrínseco de las columnas grid y sus hijos, manteniendo el desplazamiento local sin ocultar contenido.
3. El XLSX exportaba los metadatos de una acción estructurada, pero no su descripción. Una regresión falló antes del cambio y pasó tras priorizar la descripción estructurada sobre el texto legado.
4. El informe podía incluir respuestas antiguas excluidas tras reabrir/finalizar y desactivar ítems. Se sustituyó una heurística insuficiente por membresía persistida y se probaron tanto el caso original como una segunda desactivación.
5. Una acción P/NC quedaba inaccesible al pasar la respuesta a C/NA. La API conserva lectura e historial, pero rechaza su edición mientras no exista una brecha vigente. La interfaz distingue errores de permisos/servidor/red de ausencia legítima y solicita confirmación antes de eliminar evidencia.

Las regresiones RED y GREEN se ejecutaron realmente. Los resúmenes de trabajadores no se tomaron como prueba suficiente; la coordinación inspeccionó los cambios y repitió las pruebas centrales. Una hipótesis inicial del harness sobre `actionText` se corrigió al comprobar el contrato estructurado `improvementAction`; no se atribuye ese error de prueba a producción.

## 9. Entrega y contribuciones

Erick implementó inicialmente métricas, tablero y reportes, y realizó las correcciones y verificación transversal de esta candidata. Carlos aportó fichas, historial, manual técnico, ARQ-01 v2, datos del catálogo (V4, citas y relaciones) y material de requisitos, modelo de datos y justificación para el informe; Sebastián aportó evidencias, acciones y el borrador del manual de usuario; Jonathan aportó administración, roles, accesibilidad y controles de CI/despliegue. Los commits y PR conservan la autoría real; esta síntesis no acredita que cada integrante haya ejecutado la aceptación final.

El PR #66 se fusionó a develop mediante `d40aaf9`, con CI aprobado. Por instrucción de Erick se integró el árbol funcional original de Jonathan y se trasladaron las correcciones administrativas a #17. El PR #67 usaba la misma rama hacia main y fue cerrado como publicación prematura/duplicada, no fusionado. Los PR #68/#69 se revisaron e integraron; #70/#71 publicaron V11 en main `b00a7b6`. La ampliación de checklists se prueba en `9441b38` y se revisa en #72. No se reutiliza una aprobación anterior para autoaprobar esta ampliación.

## 10. Limitaciones y aceptación pendiente

Se entrega un inventario académico trazable de las catorce partes. El cierre académico todavía requiere contraste normativo independiente, sin confundirlo con contar ítems; validación del manual con otra persona; instalación en otro equipo físico; RNF-04 en el laboratorio exigido; aceptación real y ensayo de demostración del equipo; revisión independiente, integración y publicación final. El intento automatizado de contrastar catorce enlaces oficiales recibió HTTP 403 en todos ellos, y un navegador también encontró un intersticial: el resultado directo es no concluyente, no evidencia de enlaces rotos. Un contraste independiente mediante índices de páginas oficiales corroboró 13 de los 14 enlaces; su registro distingue ese método de una respuesta HTTP exitosa. La referencia restante y la disponibilidad directa requieren comprobación adicional.

Esta candidata prepara código probado, manuales y evidencia reproducible para revisión. No contiene actas firmadas, horas inventadas ni una aceptación académica que no haya ocurrido.

## Declaración de asistencia de IA

La declaración se consolida por integrante a partir de los registros disponibles, sin inferir herramientas por la autoría de un commit.

- **Erick Obando:** utilizó Hermes para coordinación, revisión, ejecución y consolidación documental. Trabajadores OpenCode con modelos publicados con precio cero apoyaron revisiones, regresiones y un borrador documental; al agotarse la cuota gratuita no se habilitó una alternativa de pago. La coordinación corrigió una propuesta heurística insuficiente y completó/verificó los artefactos. Esta corrección del informe y sus comprobaciones documentales también fueron asistidas por Hermes.
- **Carlos Caiza:** utilizó T3 Code con agentes de desarrollo con IA (OpenCode, Claude Code y Antigravity) como apoyo para redactar código, pruebas y documentación técnica, ejecutar verificaciones y asistir en revisiones de PR. Las decisiones de alcance, validación y aceptación son responsabilidad del integrante; las revisiones asistidas no sustituyen la revisión de pares. Fuente: texto proporcionado por Carlos en su revisión de #68 del 13 de diciembre de 2026.
- **Jonathan Jaguaco:** declaró OpenCode con un modelo de lenguaje como apoyo para redactar código, pruebas y documentación y ejecutar comandos de verificación. Las decisiones de alcance, revisión de riesgos, aceptación y firma corresponden a las personas; los resultados declarados provienen de ejecuciones reales de su entrega. Fuente: `aporte-jonathan-jaguaco.md`, §6.
- **Sebastián Lasso — declaración directa comunicada por Erick:** según la comunicación transmitida por Erick el 13 de diciembre de 2026, Sebastián utilizó Codex como asistencia para programar bajo sus propias instrucciones y dirección. No se conocen el modelo ni los prompts; no se atribuye asistencia de Codex a todo su código ni a archivos concretos no declarados. La confirmación recibida sustituye la solicitud histórica de confirmación pendiente, sin inventar detalle adicional.

La aceptación y revisión siguen siendo responsabilidad de los integrantes. La asistencia de IA y un CI aprobado no sustituyen la revisión de pares, las firmas ni la aceptación académica.

## Referencias

Caiza, C. (2026). *Aporte de Carlos Caiza al informe técnico final*, §§1–4 [Documento interno: `docs/informe-tecnico/aporte-carlos-caiza.md`; inventario actualizado aquí a V11].

Caiza, C. (2026). *Revisión del PR #68*, 13 de diciembre [Declaración de herramientas de IA y observaciones del informe en GitHub].

Equipo ISO-Guía 29110. (2026). *DIS-01: Modelo físico* y migraciones V1–V11 [Documentos y SQL del repositorio].

Jaguaco, J. (2026). *Aporte de Jonathan Jaguaco al informe técnico final*, §6 [Declaración de IA: `docs/informe-tecnico/aporte-jonathan-jaguaco.md`].

Equipo ISO-Guía 29110. (2026). REQ-01: Especificación de requisitos [Documento interno del repositorio].

Equipo ISO-Guía 29110. (2026). ARQ-01: Arquitectura del sistema [Documento interno del repositorio].

Caiza, C. (2026). MT-01: Manual técnico de ISO-Guía 29110 [Manual y registro histórico de instalación; actualización de integración por E. Obando].

Jaguaco, J. (2026). Entrega de administración, roles, accesibilidad y CI: Sprint 3 [PR #66 y documentación de pruebas].

Obando, E. (2026). IP-01: Regresión de integración final y evidencia ejecutable [tests/e2e/erick_final_integration.py; docs/testing/evidence/s3-final/].

La bibliografía identifica las fuentes realmente disponibles. No se cita como consultado el contenido protegido de normas ISO que el equipo todavía no ha aportado.
