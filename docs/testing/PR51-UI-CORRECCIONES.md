# PR #51 — Correcciones verificadas

Head original: `4e0f06cec383d8819c245fbfbe550dbf47a021b9`; base `develop`.

## Regresiones y corrección

1. Cabecera: a 320 px el texto terminaba en x=215.17 y las acciones comenzaban en x=157.75. Se permite wrap de cabecera y se evita contraer la marca; las acciones se conservan.
2. Buscador: el campo medía 320 px de alto en móvil por heredar `flex-basis:320px` en un contenedor vertical. Se restablece `flex:none` en el breakpoint; resultado 74.58 px.
3. Contraste: los cuatro casos de texto secundario sobre superficies claras fallaron antes del cambio (4.06, 3.63, 1.86 y 1.66). Tokens claros oscurecidos; token separado para conservar texto claro sobre superficies oscuras. Las cuatro regresiones ahora pasan.
4. Guía real en `frontend/DESIGN.md`; el documento estético previo queda marcado como referencia, no como implementación.

## Verificación local

- `cd frontend && npm test`: 5 archivos, 67 pruebas aprobadas.
- `npm run lint`: exit 0; única advertencia preexistente `set-state-in-effect` en OrganizationsPage.tsx:88, ajena a estas correcciones.
- `npm run build`: aprobado.
- Chrome / Playwright: 320, 375, 390, 768 y 1440 px; cabecera sin superposición, campo de búsqueda de 74.58 px, sin desbordamiento horizontal del documento.
- Pasadas RED y GREEN observadas en navegador para cabecera y altura del buscador, y en Vitest para contraste.

Capturas con datos sintéticos: [móvil 320 px](assets/pr51-320.png) y [escritorio 1440 px](assets/pr51-1440.png).
También se comprobaron los límites 600, 601, 650, 760, 900 y 901 px sin superposición.
Revisión independiente con OpenCode DeepSeek Flash: sin bloqueantes; hallazgos y pruebas verificados por el coordinador.

## Repetir la comprobación de layout

Iniciar `npm run dev -- --host 127.0.0.1 --port 4175 --strictPort` desde `frontend`.
Ejecutar el archivo `docs/testing/PR51-UI.browser.js` con Playwright MCP `browser_run_code_unsafe`, parámetro `filename` con ruta absoluta.
El harness crea y cierra una pestaña propia y devuelve los resultados por ancho. Usa fixtures explícitas de API: NO acredita integración con backend real ni funcionalidad de módulos pendientes.

La corrección no cambia autenticación, permisos, API ni lógica de organizaciones. El flujo para la siguiente tarea es rama nueva desde `develop` actualizado; no añadir trabajo de biblioteca a este PR de diseño.
