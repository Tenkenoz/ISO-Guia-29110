# Autenticación frontend contra API real — Sprint 2 / issue #46

Alcance: integración real del frontend con el contrato `docs/api/openapi.yaml`.
Se modificaron `frontend/` y este documento; no se tocó backend, migraciones ni
módulos de otros responsables. Los cambios quedaron sin commit para revisión
del coordinador.

## Contrato aplicado

- Base exacta: `VITE_API_BASE_URL`, por defecto `/api/v1`; en desarrollo Vite
  reenvía `/api` a `http://localhost:8080`.
- `POST /auth/login` → cuerpo `{ email, password }`; respuesta
  `{ accessToken, tokenType: "Bearer", expiresIn, user: { id, fullName, email, role } }`.
- `POST /auth/refresh` → cookie HttpOnly `refresh_token`; respuesta
  `{ accessToken, tokenType: "Bearer", expiresIn }`.
- `GET /auth/me` → Bearer; respuesta `UserDetail` con `fullName`, `email`, `role`.
- `POST /auth/logout` → Bearer; `204`.
- Adaptador interno conserva `Sesion { token, usuario: { nombre, correo, rol } }`.
- El access token vive solo en memoria. Se elimina cualquier resto de
  `iso-guia-sesion` en `sessionStorage`/`localStorage` y nunca se confía en él.

## TDD ejecutado (comandos y resultados reales)

Directorio: `/home/erickobando/.hermes/cache/scratch/iso-s2-erick/auth-ui/frontend`.

### 1. Preparación

```sh
npm ci
```

Resultado real: `added 104 packages, and audited 105 packages in 1s`, `found 0 vulnerabilities`.

### 2. RED — pruebas escritas antes de la implementación

```sh
npm test -- --reporter=verbose
```

Resultado real (extracto):

```text
FAIL src/App.test.tsx
Error: Failed to resolve import "./auth/apiClient" ... Does the file exist?
FAIL src/auth/apiClient.test.ts
Error: Failed to resolve import "./apiClient" ... Does the file exist?
FAIL src/auth/authService.test.ts
Error: Failed to resolve import "./apiClient" ... Does the file exist?
Test Files  3 failed (3)
     Tests  no tests
```

La suite falló porque aún no existía el cliente API real y la app seguía usando
demo con `sessionStorage`; ese era el comportamiento faltante esperado.

### 2b. RED — regresiones de carreras y logout (follow-up)

Se agregaron primero las pruebas de: logout con token expirado, logout ante 401,
cierre local sin red, recarga tras cierre local, refresh pendiente + logout,
refresh pendiente + login nuevo y 401 rezagado con `fetch` diferido.

```sh
npm test -- --reporter=verbose
```

Resultado real antes de implementar el arreglo:

```text
Test Files  3 failed (3)
      Tests  10 failed | 41 passed (51)
```

Las fallas fueron las esperadas: `cerrarSesion()` todavía devolvía `undefined`
en vez de `revocado`/`solo-local`, el refresh pendiente se instalaba después del
login nuevo y el 401 rezagado lanzaba un segundo refresh.

### 3. GREEN — implementación

```sh
npm test -- --reporter=verbose
```

Resultado real:

```text
Test Files  3 passed (3)
     Tests  52 passed (52)
```

Cobertura verificada:

- `apiClient.test.ts`: URL `/api/v1`, `credentials: include`, Bearer, refresh
  único con 401 simultáneos, 401 rezagado que reutiliza el token ya renovado sin
  segundo refresh, reintento máximo una vez, expiración proactiva (incluido
  `apiFetch('/auth/logout')`), fallo de refresh con limpieza/notificación,
  exclusión de login/refresh, refresh concurrente explícito y notificaciones de
  cambio de token.
- `authService.test.ts`: request exacto `{email,password}`, mapeo
  `accessToken/user.fullName/user.email/user.role` a `Sesion`, tres roles,
  credenciales 401 sin token, respuesta incompleta rechazada, arranque
  `refresh → /auth/me`, anónimo sin `/auth/me`, logout Bearer confirmado, logout
  sin red que reporta cierre solo local, renovación única de token expirado antes
  del logout, 401 de logout con un único refresh/reintento, refresh pendiente
  esperado antes de revocar, refresh pendiente descartado tras login nuevo y
  recarga que no restaura una cookie tras cierre local.
- `App.test.tsx`: estado «Cargando sesión…» durante el arranque, ruta protegida
  que espera el refresh, login real, error de credenciales, recarga autenticada,
  storage viejo no confiado y borrado, logout autenticado, logout fallido que
  cierra la UI, aviso de cierre solo local sin restaurar sesión al recargar,
  `/login` con sesión, 404 autenticada y matriz de permisos ARQ-01 para los tres
  roles.

### 3b. Arreglos de carreras aplicados

- **Epoch de sesión + epoch de refresh:** un login nuevo abre una generación y
  un refresh viejo ya no puede instalar su `accessToken` ni notificar la sesión.
  Limpiar el token invalida los refresh en vuelo sin confundirse con un login.
- **Logout ordenado:** se espera cualquier refresh pendiente para que la cookie
  final sea la que se revoca; luego se cierra la generación. Un token expirado se
  renueva una sola vez antes del Bearer (o ante el primer 401), con un máximo de
  un refresh y un reintento por cierre.
- **Logout local honesto:** si la red o el servidor impiden confirmar la
  revocación, la UI se cierra y se reporta «solo local». Se deja una marca de
  sesión (sin token) para que una recarga no restaure en silencio la cookie; un
  login nuevo limpia la marca.
- **401 rezagados:** si otra petición ya cambió el token, el 401 tardío reutiliza
  el token vigente; no se rota de nuevo. Cada petición original se reintenta como
  máximo una vez.

### 4. Verificación final

```sh
npm test
npm run lint
npm run build
```

Resultados reales:

```text
Test Files  3 passed (3)
     Tests  52 passed (52)
```

```text
> frontend@0.0.0 lint
> oxlint
```

(sin errores ni advertencias; código de salida 0)

```text
> frontend@0.0.0 build
> tsc -b && vite build
vite v8.4.1 building client environment for production...
transforming...
✓ 38 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.45 kB │ gzip:   0.29 kB
dist/assets/index-Ch9eZn3x.css    0.04 kB │ gzip:   0.06 kB
dist/assets/index-BCusOmtb.js   270.06 kB │ gzip:  85.84 kB

✓ built in 168ms
```

## Archivos principales

- `frontend/src/auth/apiClient.ts`: cliente `fetch` genérico, memoria del token,
  lock de refresh por generación, epoch de sesión/refresh, reintento 401,
  logout ordenado y notificaciones.
- `frontend/src/auth/authService.ts`: contrato wire, adaptador `Sesion`, login,
  restauración, resultado de logout remoto/local y protección de recarga tras
  cierre local.
- `frontend/src/auth/sesion.ts`: descarte del storage demo y marca de cierre
  local no confirmado (sin access token).
- `frontend/src/auth/AuthContext.tsx`: arranque refresh → `/auth/me`, estado de
  carga, sincronización del token y aviso de cierre solo local.
- `frontend/src/auth/ProtectedRoute.tsx`: protección de redirecciones durante la
  carga.
- `frontend/src/pages/LoginPage.tsx`: login real conservando estilos.
- `frontend/src/config.ts`, `frontend/vite.config.ts`, `frontend/.env.example`,
  `frontend/README.md`: URL base exacta y proxy local.
- `frontend/src/App.test.tsx`, `frontend/src/auth/*.test.ts`,
  `frontend/src/test/http.ts`: pruebas con `fetch` simulado.

## Límites y pendientes centrales

- No se ejecutó un navegador real ni un backend vivo desde esta entrega; la
  integración de navegador queda para la validación central.
- Nginx/despliegue y CORS productivo se resuelven de forma central.
- La autorización definitiva por rol permanece en el servidor; el frontend solo
  conserva la navegación visual de ARQ-01 §4.2.
