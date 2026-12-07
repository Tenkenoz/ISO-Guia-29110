# Revisión local PR #44 — UI y autenticación simulada

## Alcance y referencias

- Rama inspeccionada: `feature/jonathan-ui-auth`.
- Referencias leídas: `docs/evidencias-iso29110/ARQ-01-arquitectura.md` §4.2,
  `docs/api/README.md` y contrato `docs/api/openapi.yaml` (autenticación y esquemas).
- Solo correcciones del frontend y esta evidencia. Sin backend, rediseño general,
  commits, push ni escrituras GitHub por esta revisión.
- El contrato **planifica** `POST /api/v1/auth/login` con `email`/`password`;
  el servicio simulado no lo implementa ni realiza peticiones HTTP. Se corrigió
  la referencia informal anterior a `/api/auth/login` en comentarios y README.
- No se alteró `permisos.ts`: biblioteca/tablero para los tres roles;
  evaluaciones solo Evaluador; administración solo Administrador (ARQ-01).
  El contrato futuro tiene permisos más amplios para algunas operaciones de
  evaluaciones: su conciliación queda para integración real, sin ampliar esta UI.

## Hallazgos y correcciones

| Hallazgo | Corrección | Evidencia automatizada |
|---|---|---|
| JSON válido como `{}` se aceptaba por cast y rompía `Layout` al leer `usuario.rol` | Validación de estructura, tipos, cadenas no vacías y rol conocido antes de restaurar | `src/App.test.tsx`: sesiones inválidas y restauración válida |
| JSON malformado se ignoraba pero quedaba almacenado | Borrado seguro de sesión inválida; si el navegador bloquea storage, inicia sin sesión | Caso de JSON `{` |
| Credenciales públicas aceptadas también en producción | Demo habilitada por defecto solo en desarrollo; opt-in literal `VITE_ENABLE_DEMO_AUTH=true` para builds | `src/auth/authService.test.ts`: matriz de entorno y rechazo/activación |
| Sesión demo previa podía restaurarse aun sin querer demo | Se descarta cuando la demo está deshabilitada | Prueba de restauración con demo desactivada y smoke del bundle |
| Login podía confundirse con autenticación real | Aviso explícito de demo o de autenticación pendiente; botón deshabilitado sin demo | Pruebas de texto/estado accesible del formulario |
| Warning `react(only-export-components)` | Contexto y hook separados del archivo que exporta el provider | `npm run lint` sin warnings |

La validación del almacenamiento **no es seguridad de autenticación**: el usuario
puede modificar `sessionStorage`. No se comprueban JWT ni permisos de servidor.
Las vistas 403/404 son estados de navegación cliente, no respuestas HTTP de API.

## TDD observado (RED → GREEN)

1. Primera prueba `{}`: **falló** con `TypeError: Cannot read properties of undefined
   (reading 'rol')` en `Layout.tsx`. Se añadió validación → **1/1 pasó**.
2. Casos inválidos ampliados: **1 fallo / 9 pasaron**, porque `{` seguía en storage.
   Se añadió limpieza en error de parseo → **10/10 pasaron**.
3. Login de producción sin activación: **falló** porque la promesa resolvía con
   `token-simulado`. Se añadió guardia de configuración → **11/11 pasaron**.
4. Restauración con demo desactivada: **falló** porque mostraba el inicio autenticado.
   Se aplicó la misma guardia a restauración → **12/12 pasaron**.
5. Avisos del formulario: **2 fallos / 11 pasaron** por textos inexistentes.
   Se añadieron avisos y bloqueo del botón → **14/14 pasaron**.
6. Se añadieron pruebas de regresión de comportamientos existentes y se separó
   contexto/hook manteniendo la suite verde. Resultado final: **53/53 pasaron**.

## Cobertura reproducible

Herramientas: Vitest 5.1.2, jsdom y Testing Library. Se renderiza `App` con su router,
provider y servicio reales, sin mock de autenticación ni backend. Los tests de
configuración sustituyen variables de entorno y se restauran entre casos.

- Login por Administrador, Evaluador y Consultor, persistencia y menú permitido.
- Contraseña incorrecta y correo desconocido, sin creación de sesión.
- Logout, borrado y bloqueo de ruta al remontar la aplicación.
- Acceso anónimo a inicio, módulos, 403 y ruta desconocida → `/login`.
- Matriz completa de tres roles por cuatro módulos, independiente de `MODULOS`:
  accesos válidos y redirecciones a 403.
- Restauración válida y redirección de `/login` autenticado al inicio.
- Ruta desconocida autenticada → 404; enlace de vuelta al inicio.
- JSON malformado, null, arrays, primitivos, objeto vacío, usuario nulo,
  token vacío, rol desconocido y nombre de tipo incorrecto.
- Configuración por defecto en desarrollo/producción, desactivación explícita,
  valores no válidos (`1`, `TRUE`, vacío), activación explícita en producción,
  normalización de correo y contraseña sin normalizar.

## Ejecución final real

Desde `frontend/`, con Node **v26.7.0** y npm **11.19.0**:

```sh
npm ci --ignore-scripts
npm test
npm run lint
npm run build
git diff --check
```

| Comando | Resultado observado |
|---|---|
| `npm ci --ignore-scripts` | 104 paquetes instalados; 105 auditados; 0 vulnerabilidades reportadas |
| `npm test` | 2 archivos, 53 pruebas aprobadas; duración 4.45 s |
| `npm run lint` | Salida limpia, exit 0; sin warning de refresh |
| `npm run build` | TypeScript y Vite 8.4.1 aprobados; 36 módulos transformados |
| `git diff --check` | Sin errores de whitespace |

También se repitieron pruebas/lint/build con Node **v22.23.5** (rama de CI),
con el mismo resultado: 53/53 pruebas, lint limpio y build aprobado. Comando:

```sh
npm exec --yes --package=node@22 --call 'node --version && npm test && npm run lint && npm run build'
```

Las dependencias de pruebas requieren al menos Node 22.22.2 en la rama 22.

El build inicial no encontró `react-router-dom` en el `node_modules` local, aunque
estaba declarado en el manifiesto. La instalación reproducible de dependencias
resolvió ese estado local; no fue necesario cambiar la dependencia del router.
Se añadieron dependencias de pruebas y se actualizó `package-lock.json`.

### Smoke adicional del bundle de producción

Se ejecutó el JavaScript **compilado real** con jsdom, no solo módulos bajo Vitest:
una sesión demo previa se eliminó, `/biblioteca` redirigió a `/login`, apareció el
aviso de desactivación y el botón permaneció deshabilitado. Exit 0. Para repetir
tras un build normal con la variable demo ausente (no usar el build opt-in):

```sh
node --input-type=module <<'JS'
import { readFileSync } from 'node:fs'
import { JSDOM } from 'jsdom'
import assert from 'node:assert/strict'
const html = readFileSync('dist/index.html', 'utf8')
const asset = html.match(/src="([^"]+\.js)"/)[1]
const dom = new JSDOM('<div id="root"></div>', {
  url: 'http://localhost/biblioteca',
  runScripts: 'outside-only', pretendToBeVisual: true,
})
dom.window.sessionStorage.setItem('iso-guia-sesion', JSON.stringify({
  token: 'token-simulado',
  usuario: { nombre: 'Admin Demo', correo: 'admin@iso-guia.test', rol: 'ADMINISTRADOR' },
}))
dom.window.eval(readFileSync('dist' + asset, 'utf8'))
await new Promise(resolve => setTimeout(resolve, 100))
assert.equal(dom.window.location.pathname, '/login')
assert.equal(dom.window.document.querySelector('button').disabled, true)
assert.equal(dom.window.sessionStorage.getItem('iso-guia-sesion'), null)
assert.match(dom.window.document.body.textContent, /Inicio de sesión demo desactivado/)
console.log('Smoke bundle producción: login deshabilitado, sesión demo descartada, ruta protegida redirige a /login')
dom.window.close()
JS
```

## Límites y pendientes

- Sin bloqueos locales restantes para el alcance de UI/demo.
- Autenticación JWT, refresh/logout real y autorización obligatoria del backend
  siguen pendientes de integración; no se simula su implementación.
- El diseño visual general se trata aparte, sin imponer Tailwind.
- No se ejecutaron E2E en navegador real, despliegue Docker/Nginx ni pruebas de API.
- La integración de `npm test` en CI, revisión final, commits/push y merge quedan
  a cargo del responsable del PR; esta revisión no los realizó.
