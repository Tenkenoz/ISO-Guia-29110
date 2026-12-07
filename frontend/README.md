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
| `VITE_API_URL` | URL base del backend Spring Boot | `http://localhost:8080` |

Copia `.env.example` como `.env` y ajusta los valores. El archivo `.env` no se
versiona. Las variables `VITE_*` son públicas en el navegador: no deben contener
secretos.

## Usuarios de prueba (solo desarrollo, login simulado)

Contraseña de los tres: `demo1234`

| Correo | Rol |
|---|---|
| `admin@iso-guia.test` | Administrador |
| `evaluador@iso-guia.test` | Evaluador |
| `consultor@iso-guia.test` | Consultor |

Estos usuarios no existen en el backend. No hay peticiones HTTP de autenticación,
JWT, renovación ni revocación real. `sessionStorage` es modificable por el usuario:
la validación de su estructura solo evita errores de interfaz, no autentica.
Los permisos visuales conservan ARQ-01 §4.2; la autorización real deberá hacerse
en servidor. El contrato de planificación está en
[`docs/api`](../docs/api/README.md): el login previsto es
`POST /api/v1/auth/login`, con `email` y `password`, y aún no está integrado.

### Habilitar o deshabilitar la demo

| Entorno | Sin `VITE_ENABLE_DEMO_AUTH` | `true` | `false` u otro valor |
|---|---|---|---|
| `npm run dev` | Habilitada | Habilitada | Deshabilitada |
| `npm run build` / `npm run preview` | Deshabilitada | Habilitada explícitamente | Deshabilitada |

`VITE_ENABLE_DEMO_AUTH` es configuración **de compilación**, pública y no secreta.
Solo el literal `true` habilita explícitamente la demo. El `.env.example` mantiene
la variable comentada para conservar el valor por defecto del entorno.

```sh
# Demostración local de desarrollo (por defecto)
npm run dev
# Deshabilitar demo también en desarrollo
VITE_ENABLE_DEMO_AUTH=false npm run dev
# Build normal: demo cerrada por defecto
npm run build
# Solo para una demostración intencional, NO autenticación de producción
VITE_ENABLE_DEMO_AUTH=true npm run build
npm run preview
```

Reinicia Vite después de cambiar `.env`; para un build existente debes recompilar.
Establecer variables al ejecutar `preview` o en el contenedor Nginx no cambia los
valores ya compilados. El Dockerfile actual no expone argumentos para esta opción;
su compilación normal mantiene la demo cerrada. Cuando está desactivada, no se
aceptan credenciales demo ni se restaura una sesión demo previa. La UI informa
que la autenticación real está pendiente y deshabilita el envío.

## Verificación reproducible

Desde `frontend/` (Node 22.22.2 o superior dentro de la rama 22; también son
compatibles Node 24.15+ y 26+, según las dependencias fijadas):

```sh
npm ci
npm test
npm run lint
npm run build
```

`npm test` ejecuta Vitest, jsdom y Testing Library, sin servidor backend: login de
los tres roles, credenciales incorrectas, logout/persistencia, permisos directos
ARQ-01, anónimos, vistas 403/404, sesiones inválidas y configuración demo.
Estas son pruebas de integración de UI y de servicio simulado, no E2E de navegador
ni pruebas de autorización del servidor. Evidencia de revisión:
[`docs/testing/REVISION-PR-44.md`](../docs/testing/REVISION-PR-44.md).
