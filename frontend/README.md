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

Estos usuarios no existen en el backend. Se reemplazan por el login real cuando
esté disponible el endpoint `POST /api/auth/login`.
