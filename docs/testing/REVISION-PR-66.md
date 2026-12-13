> Estado vigente 13/12/2026: #66 integrado en develop (`d40aaf9`) con su árbol funcional original. Los fixes administrativos se retiraron del PR por reversión normal y se conservan en la candidata #17 de Erick; los resultados siguientes son históricos y no una aprobación de sus correcciones propias.

# Revisión asistida de PR #66 y corrección de campos de ítem

Fecha: 13/12/2026. Base revisada: `ede7d007f4f73ab2dc0d0f42ec67c892f9f66fcb`.

## Verificación de la base

- Backend: `./mvnw -B verify`, JDK 21, Docker/PostgreSQL/Testcontainers: 113 pruebas, cero fallos/errores/omitidas; XML Surefire contabilizados.
- Frontend: `npm ci`, lint, `npm test`, build: 132 pruebas; 19 advertencias de lint y ningún error; compilación correcta.
- Contratos: validación de los tres YAML correcta (12/29/37 rutas respectivas).
- Revisión adicional de backend y frontend/despliegue mediante OpenCode `deepseek-v4.1-flash-free#low`, entrada/salida cero verificadas en catálogo y smoke real. Los resultados se contrastaron con código y regresión; no sustituyen la revisión del integrante.

## Hallazgo confirmado y corrección

`AdminCatalogService` devolvía `producto_esperado` como `expectedEvidence` y sobrescribía ese producto al editar la evidencia esperada. Producto y evidencia son conceptos y columnas distintas. La regresión `editarEvidenciaEsperadaNoSobrescribeProductoEsperado` falló: esperaba «Acta de revisión» y obtuvo «Plan del proyecto».

Corrección mínima: leer/escribir `evidencia_esperada`, conservar `producto_esperado` al actualizar y no inventar un producto al crear. La API de este PR sigue sin ofrecer edición del producto esperado: esa limitación no se oculta mediante duplicación de campos.

Regresión y clase `AdminApiIntegrationTest`: cinco pruebas aprobadas, cero fallos/errores/omitidas. Backend completo corregido: `./mvnw -B verify`, 114 pruebas aprobadas, cero fallos/errores/omitidas; PostgreSQL/Testcontainers ejecutados. Esta corrección debe revisarla Carlos o Jonathan: Erick es autor de la corrección, por tanto no se autoaprueba el PR corregido. No se alteraron protecciones ni se usó merge administrativo.

## Regresión responsive adicional

La prueba real en Chromium a 390 px encontró que la pestaña Normas ensanchaba la página a 836 px. `grid-template-columns: 1fr` conservaba el ancho mínimo intrínseco de la tabla. Se usan `minmax(0, 1fr)` y `min-width: 0` en hijos del grid, conservando el desplazamiento local de la tabla, sin ocultar contenido.

Después de corregir: `tests/e2e/admin_responsive.py` ejecutado sobre JAR/PostgreSQL 16 y Chromium reales, las cinco pestañas de administración pasan a 390 px. Evidencia: `docs/testing/evidence/pr66-responsive/`. Frontend reejecutado: 132 pruebas, lint sin errores (19 advertencias) y build correctos. El hallazgo RED se conserva además en la evidencia local de la integración final; no se confunde un error inicial del selector del harness («Nueva familia» es encabezado, no botón) con un defecto de la aplicación.

## Límites independientes de esta corrección

El XLSX de la base omite la descripción de acciones estructuradas aunque incluye sus otros datos; corresponde a la integración final de #17, no fue introducido por este PR. También siguen en #17 el inventario normativo autorizado, instalación en otro equipo físico, validación por otra persona, RNF-04 de laboratorio y aceptación/publicación final. No equivalen a entregables aceptados por tener CI verde.

PR #67 usa la misma rama contra `main`; no es una segunda implementación. La publicación final deberá partir de `develop` integrado y revisado, no saltar el flujo de cierre.
