# React + TypeScript + Vite

This template provides a minimal setup to get React working in Vite with HMR and some Oxlint rules.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Oxc](https://oxc.rs)
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/)

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the Oxlint configuration

If you are developing a production application, we recommend enabling type-aware lint rules by installing `tsrs` and editing `.oxlintrc.json`:

```json
{
  "$schema": "./node_modules/oxlint/configuration_schema.json",
  "plugins": ["react", "typescript", "oxc"],
  "options": {
    "typeAware": true
  },
  "rules": {
    "react/rules-of-hooks": "error",
    "react/only-export-components": ["warn", { "allowConstantExport": true }]
  }
}
```

See the [Oxlint rules documentation](https://oxc.rs/docs/guide/usage/linter/rules) for the full list of rules and categories.

## Variables de entorno

| Variable | Descripción | Valor de ejemplo |
|---|---|---|
| `VITE_API_BASE_URL` | URL base exacta del API, incluyendo `/api/v1` | `/api/v1` u `http://localhost:8080/api/v1` |

Copia `.env.example` como `.env` y ajusta los valores. El archivo `.env` no se
versiona. Las variables `VITE_*` son públicas en el navegador: no deben contener
secretos.

Valor por defecto: `/api/v1`. En `npm run dev`, Vite reenvía `/api` a
`http://localhost:8080`, de modo que el navegador usa el mismo origen y la cookie
HttpOnly de refresh funciona sin depender de CORS. Si frontend y backend están en
orígenes distintos, configura una URL absoluta que termine exactamente en
`/api/v1`. El despliegue Nginx se resuelve de forma central.

## Autenticación real

La ruta por defecto siempre usa el backend real, también en desarrollo. No hay
usuarios demo ni tokens simulados en el flujo principal. Contrato tomado de
[`docs/api/openapi.yaml`](../docs/api/openapi.yaml):

| Acción | Petición | Respuesta usada |
|---|---|---|
| Login | `POST /api/v1/auth/login` con `{ email, password }` | `LoginResponse`: `accessToken`, `tokenType`, `expiresIn`, `user.{fullName,email,role}` |
| Recarga | `POST /api/v1/auth/refresh` con cookie `refresh_token` | `TokenResponse`: `accessToken`, `tokenType`, `expiresIn` |
| Usuario | `GET /api/v1/auth/me` con `Authorization: Bearer` | `UserDetail`: `fullName`, `email`, `role` |
| Logout | `POST /api/v1/auth/logout` con `Authorization: Bearer` | `204` |

El access token se mantiene **solo en memoria**; nunca se guarda en
`sessionStorage` ni `localStorage`. Al recargar se renueva con la cookie HttpOnly y
luego se consulta `/auth/me`; mientras termina ese arranque la UI muestra
«Cargando sesión…» y no redirige con estado incompleto. El cliente usa
`credentials: 'include'`, comparte un único refresh entre peticiones 401
simultáneas, reintenta una sola vez y no renueva en `/auth/login` ni
`/auth/refresh`. El logout usa un flujo dedicado que, si el token expiró o la
primera petición responde 401, puede renovar una sola vez para enviar un Bearer
válido y revocar la cookie; no hay renovación recursiva ni reintentos
adicionales. El logout limpia la UI aunque el servidor o la red fallen. Los
permisos visuales conservan ARQ-01 §4.2; la autorización real siempre la valida
el servidor.

## Verificación reproducible

Desde `frontend/` (Node 22.22.2 o superior dentro de la rama 22; también son
compatibles Node 24.15+ y 26+, según las dependencias fijadas):

```sh
npm ci
npm test
npm run lint
npm run build
```

`npm test` ejecuta Vitest, jsdom y Testing Library con `fetch` simulado, sin
servidor backend: contrato exacto de login/refresh/me/logout, adaptación
`fullName/email/role` a la sesión interna, reintento 401 una sola vez, refresh
concurrente compartido, expiración, fallo de refresh, arranque con cookie y
`/auth/me`, estado de carga, logout con fallo, storage inválido no confiado y
permisos ARQ-01. No son E2E de navegador ni pruebas de autorización del servidor.
Registro de esta entrega:
[`docs/testing/AUTH-FRONTEND.md`](../docs/testing/AUTH-FRONTEND.md).
