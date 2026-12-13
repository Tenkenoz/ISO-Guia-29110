# Evidencia S3 — Jonathan Jaguaco (#23)

Datos sintéticos. No acreditan conformidad ISO ni reemplazan la revisión de
pares.

| Archivo | Origen | Contenido |
|---|---|---|
| `evidencia-http.json` | JAR real + PostgreSQL 16 + perfil demo | 19 comprobaciones HTTP: CRUD admin, catálogo público, login, 401/403/409/400, auditoría y baja lógica. |
| `browser-evidence.json` | Chromium 136 headless + Vite + backend real | 11 comprobaciones: login, ruta administrativa, pestañas con teclado, enlace de salto, contraste AA representativo, overflow 1440/390 y RBAC de interfaz. |
| `browser-crud-evidence.json` | Chromium + backend + PostgreSQL reales | 4 comprobaciones: crear familia, usuario y norma desde la UI y verificar persistencia tras recargar. |
| `admin-desktop.png` | Chromium 1440×900 | Pantalla de administración, pestaña Familias, foco visible. |
| `admin-mobile.png` | Chromium 390×844 | Rejilla responsive sin desbordamiento. |
| `admin-crud.png` | Chromium 1440×1000 | Normas creadas desde la UI y formulario de alta. |
| `rbac-evaluador.png` | Chromium 1440×900 | Evaluador redirigido a «Acceso denegado (403)». |
| `security-local.json` | Trivy 0.59.1, Gitleaks 8.24.0, npm audit | Hallazgo HIGH de Dockerfile corregido y reejecución; alcance y límites del escaneo. |
| `deployment-evidence.json` | Docker + nginx-unprivileged | Build, `/healthz`, fallback SPA y cabeceras de seguridad. |

Los JSON no guardan tokens, contraseñas ni hashes. Los dos errores de consola
del navegador son respuestas 401 del refresh inicial sin sesión antes del login;
no son errores de JavaScript.

## Repetición

El flujo HTTP se ejecutó con un contenedor PostgreSQL desechable, el JAR
empaquetado y variables de entorno de prueba fuera de Git. El flujo de navegador
usó Vite en `127.0.0.1:5173` con proxy a `127.0.0.1:8080`. Los scripts efímeros
no se versionan porque contienen rutas locales del entorno; las comprobaciones y
resultados sí quedan en los JSON. El manual y este README describen el
procedimiento reproducible.
