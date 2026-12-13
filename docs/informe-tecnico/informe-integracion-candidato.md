# Informe técnico de integración — ISO-Guía 29110

Erick Obando, Carlos Caiza, Sebastián Lasso y Jonathan Jaguaco

Universidad de las Fuerzas Armadas ESPE — Ingeniería de Software

Aseguramiento de la Calidad del Software

13 de diciembre de 2026

Estado: candidata técnica; revisión independiente, contenido normativo y aceptación externa pendientes.

## Resumen

ISO-Guía 29110 implementa una biblioteca de normas, organizaciones, evaluaciones mediante respuestas C/P/NC/NA, evidencias, acciones de mejora, métricas, historial, reportes PDF/XLSX y administración por roles. La candidata combina las entregas funcionales del equipo y corrige defectos de integración reproducidos. La verificación central ejecutada comprende 120 pruebas backend, 140 frontend y 35 comprobaciones HTTP/navegador con PostgreSQL real. Estos resultados no acreditan conformidad ISO ni sustituyen la validación por otra persona, la instalación en otro equipo físico y la revisión independiente de los PR.

Palabras clave: ISO/IEC 29110, trazabilidad, pruebas de integración, control de acceso, evaluación de software.

## 1. Objetivo y alcance

El objetivo técnico es conservar un flujo completo desde la consulta de una norma hasta un resultado verificable de evaluación y sus evidencias. El proyecto separa la ingeniería de la plataforma de la validez del contenido normativo. El catálogo contiene catorce fichas, pero el checklist disponible es una semilla sintética de cuatro ítems para pruebas. No se presenta ese conjunto como un inventario normativo completo ni como una certificación.

El alcance vigente de Erick se registra en la issue #17: además de métricas, tablero y reportes, concentra los pendientes transferidos de Carlos y Sebastián, la regresión transversal y la aceptación final. Las issues #15 y #16 fueron cerradas administrativamente por transferencia de alcance; ese cierre no prueba que todos sus requisitos hayan sido aceptados.

## 2. Arquitectura y seguridad

El frontend utiliza React, TypeScript y Vite. El backend Spring Boot utiliza Java 21 y PostgreSQL 16; Flyway controla las migraciones. El despliegue define PostgreSQL, backend y Nginx sin privilegios. La SPA accede a `/api/v1` a través del proxy del mismo origen. Los archivos de evidencia se almacenan fuera del web root y se recuperan mediante operaciones autorizadas.

Los roles administrador, evaluador y consultor se comprueban en el servidor. El evaluador opera sus evaluaciones; el administrador tiene funciones de mantenimiento; el consultor solo accede a la lectura autorizada y no exporta reportes. Los access tokens se mantienen en memoria y la sesión utiliza refresh cookie. Las contraseñas se almacenan con BCrypt; los secretos de ejecución no se versionan.

La administración añade familias, normas, apartados, ítems, usuarios/roles y auditoría. El backend valida permisos con reglas de seguridad y anotaciones de método. La migración V9 incorpora metadatos administrativos y auditoría. La candidata de integración añade V10 para almacenar los ítems exactos que formaron parte de cada cierre de evaluación.

## 3. Reglas de métricas y conservación de resultados

El porcentaje se calcula en el servidor como ((C + 0,5 × P) / (T − NA)) × 100. Una evaluación sin respuestas tiene porcentaje cero y estado No iniciado. Cuando todos los ítems son NA, el porcentaje es nulo y el estado distingue que no existen ítems aplicables. El frontend no implementa una fórmula alternativa.

Al finalizar se exige responder los ítems activos y se conservan los conteos y el resultado. V10 registra además su membresía exacta. Así, desactivar un ítem, reabrir y volver a finalizar no permite que una respuesta antigua excluida reaparezca en el desglose. Una desactivación posterior al nuevo cierre tampoco selecciona arbitrariamente otra respuesta para completar los conteos.

El relleno histórico de V10 solo se aplica cuando todas las respuestas y sus conteos C/P/NC/NA coinciden con el resultado congelado. Los registros anteriores con respuestas sobrantes no tienen membresía inferible; se conserva esa limitación y no se fabrica su historia. La membresía no constituye una copia inmutable de todo el texto del catálogo.

## 4. Método y resultados de verificación

La ejecución central se realizó en el equipo local de desarrollo, con JDK 21 completo, Docker, PostgreSQL 16, JAR empaquetado y Chromium. No se presenta este entorno como un segundo equipo físico ni como el laboratorio externo exigido por RNF-04.

- Backend: `./mvnw -B clean verify`, 120 pruebas; cero fallos, errores u omitidas, a partir de los XML Surefire. Incluye PostgreSQL/Testcontainers y migraciones.
- Frontend: 140 pruebas en 13 archivos; lint sin errores y con advertencias; TypeScript y build de producción correctos.
- Integración: 35 comprobaciones reales sobre API y navegador. Se verificaron roles, C/P/NC/NA, métricas, creación de evidencias y acciones por API, archivo UTF-8, conservación del responsable, descarga, reinicio del backend, persistencia, PDF y XLSX mediante parsers independientes, administración y navegación.
- RNF-01 local: dos clics instrumentados desde una ficha hasta una respuesta guardada por HTTP, partiendo de una sesión y una organización existentes. No incluye registro ni autenticación.
- Responsive: las cinco pestañas administrativas se probaron a 390 px con desplazamiento local de tablas y sin ensanchar la página. La prueba independiente de PR #66 registra cinco comprobaciones.
- Contratos: tres documentos OpenAPI validados; la validación estructural no prueba por sí sola la semántica de todas las rutas.
- Documentación: manual técnico fuente/PDF sincronizado y manual de usuario con cuatro capturas reales; prueba automatizada de incrustación de imágenes en PDF.

Los escáneres del CI y sus resultados deben consultarse en el SHA de cada PR. No se afirma cero vulnerabilidades. El XLSX continúa generando una advertencia de estilo predeterminado al abrirse con openpyxl, aunque el archivo se abre y su contenido se verifica.

## 5. Defectos reproducidos y correcciones

1. Administración mezclaba el producto esperado con la evidencia esperada. La regresión devolvió Plan del proyecto cuando esperaba Acta de revisión. Se separaron los campos y se preserva el producto existente.
2. La tabla administrativa de normas ensanchaba la página móvil. Se corrigieron el mínimo intrínseco de las columnas grid y sus hijos, manteniendo el desplazamiento local sin ocultar contenido.
3. El XLSX exportaba los metadatos de una acción estructurada, pero no su descripción. Una regresión falló antes del cambio y pasó tras priorizar la descripción estructurada sobre el texto legado.
4. El informe podía incluir respuestas antiguas excluidas tras reabrir/finalizar y desactivar ítems. Se sustituyó una heurística insuficiente por membresía persistida y se probaron tanto el caso original como una segunda desactivación.
5. Una acción P/NC quedaba inaccesible al pasar la respuesta a C/NA. La API conserva lectura e historial, pero rechaza su edición mientras no exista una brecha vigente. La interfaz distingue errores de permisos/servidor/red de ausencia legítima y solicita confirmación antes de eliminar evidencia.

Las regresiones RED y GREEN se ejecutaron realmente. Los resúmenes de trabajadores no se tomaron como prueba suficiente; la coordinación inspeccionó los cambios y repitió las pruebas centrales. Una hipótesis inicial del harness sobre `actionText` se corrigió al comprobar el contrato estructurado `improvementAction`; no se atribuye ese error de prueba a producción.

## 6. Entrega y contribuciones

Erick implementó inicialmente métricas, tablero y reportes, y realizó las correcciones y verificación transversal de esta candidata. Carlos aportó fichas, historial y manual técnico; Sebastián aportó evidencias, acciones y el borrador del manual de usuario; Jonathan aportó administración, roles, accesibilidad y controles de CI/despliegue. Los commits y PR conservan la autoría real; esta síntesis no acredita que cada integrante haya ejecutado la aceptación final.

El PR #66 se fusionó a develop mediante `d40aaf9`, con CI aprobado. Por instrucción de Erick se integró el árbol funcional original de Jonathan y se trasladaron las correcciones administrativas a #17. El PR #67 usaba la misma rama hacia main y fue cerrado como publicación prematura/duplicada, no fusionado. El código de la candidata de Erick es `1b0b32f`; requiere revisión de otro integrante antes de integrar y no se autoaprueba ni modifica protecciones.

## 7. Limitaciones y aceptación pendiente

No se puede declarar terminado el proyecto mientras falten las fuentes aprobadas y el inventario de checklists de las catorce partes; validación del manual con otra persona; instalación en otro equipo físico; RNF-04 en el laboratorio exigido; aceptación real y ensayo de demostración del equipo; revisión independiente, integración y publicación final. El intento automatizado de contrastar catorce enlaces oficiales recibió HTTP 403 en todos ellos, y un navegador también encontró un intersticial: el resultado directo es no concluyente, no evidencia de enlaces rotos. Un contraste independiente mediante índices de páginas oficiales corroboró 13 de los 14 enlaces; su registro distingue ese método de una respuesta HTTP exitosa. La referencia restante y la disponibilidad directa requieren comprobación adicional.

Esta candidata prepara código probado, manuales y evidencia reproducible para revisión. No contiene actas firmadas, horas inventadas ni una aceptación académica que no haya ocurrido.

## Declaración de asistencia de IA

Se utilizó Hermes para coordinación, revisión y ejecución. Trabajadores OpenCode con un modelo publicado con precio cero apoyaron revisiones, regresiones y un borrador documental; la cuota gratuita se agotó y se comprobó el mismo bloqueo en otro modelo gratuito. No se habilitó una alternativa de pago. El coordinador corrigió una propuesta heurística insuficiente y completó/verificó los artefactos. La responsabilidad de aceptación y revisión permanece en los integrantes del equipo.

## Referencias

Equipo ISO-Guía 29110. (2026). REQ-01: Especificación de requisitos [Documento interno del repositorio].

Equipo ISO-Guía 29110. (2026). ARQ-01: Arquitectura del sistema [Documento interno del repositorio].

Caiza, C. (2026). MT-01: Manual técnico de ISO-Guía 29110 [Manual y registro histórico de instalación; actualización de integración por E. Obando].

Jaguaco, J. (2026). Entrega de administración, roles, accesibilidad y CI: Sprint 3 [PR #66 y documentación de pruebas].

Obando, E. (2026). IP-01: Regresión de integración final y evidencia ejecutable [tests/e2e/erick_final_integration.py; docs/testing/evidence/s3-final/].

La bibliografía identifica las fuentes realmente disponibles. No se cita como consultado el contenido protegido de normas ISO que el equipo todavía no ha aportado.
