# Jonathan Jaguaco — entrega integral Sprint 3 (#23)

Rama: `feature/jonathan-s3-integral`, creada desde `develop` `3302e51`
(2026-12-12). Una sola entrega de administración, RBAC, accesibilidad, CI y
endurecimiento, conforme a la replanificación de Erick.

## Estado del gate J

| Elemento | Estado |
|---|---|
| Implementación | Completa en la rama local; commits convencionales preparados. |
| Pruebas backend | 113 pruebas, 0 fallos/errores/omisiones (`./mvnw -B test`). |
| Pruebas frontend | 132 pruebas en 13 archivos (`npm test`). |
| Lint / build frontend | `npm run lint` salida 0 con 19 advertencias y sin errores; `npm run build` correcto. |
| Contratos OpenAPI | `python3 scripts/validar-contrato.py`: 3 documentos válidos. |
| Evidencia HTTP real | 19/19 comprobaciones con PostgreSQL 16 y JAR real. |
| Evidencia de navegador | 11/11 comprobaciones con Chromium 136 (escritorio y móvil). |
| CRUD desde la UI | 4/4: familia, usuario, norma y persistencia tras recarga. |
| Escáneres locales | Trivy 0.59.1 y Gitleaks 8.24.0 ejecutados; ver nota. |
| Imagen frontend | Build nginx-unprivileged, healthz, SPA y cabeceras; ver nota. |
| Revisión ajena | **Pendiente**: debe revisar Erick, o Carlos si Erick es coautor. |
| PR | [#66](https://github.com/Tenkenoz/ISO-Guia-29110/pull/66) abierto hacia `develop`; **no fusionado**. |
| CI del PR | Run `49067188811` sobre `aac31e0`: backend, frontend, contrato y seguridad **pass**. |
| Merge a develop | **Pendiente** de revisión ajena; el SHA de merge se registra al fusionar. |
| QA integral de Sebastián | Se habilita cuando el gate J esté integrado en `develop`. |

Este documento **no** declara completada la issue #23 ni la aceptación de #17.
La revisión de pares, el CI del PR y el merge son el gate real.

## Commits de la entrega (rama local)

| Commit | Contenido |
|---|---|
| `7e9c924` | `feat(admin)`: API, RBAC, migración V9, UI y pruebas de administración. |
| `f152a9e` | `fix(a11y)`: salto al contenido, foco por ruta y anclaje móvil. |
| `7297035` | `chore(ci)`: pipeline, Gitleaks/Trivy, nginx no privilegiado y contrato admin. |
| `52c9213` | `docs(architecture)`: manual PDF, ARQ-01, informe y evidencia. |
| `fd3460c` | `docs(testing)`: Gitleaks sobre la historia (68 commits, sin hallazgos). |
| `8421c70` | `fix(ci)`: aislamiento H2 de administración, Trivy v0.36.0 y ajuste de dependency-review. |
| `86c7cb8` | `fix(ci)`: retiro de dependency-review no soportado; CI del PR en verde. |

El PR #66 queda abierto para revisión de Erick/Carlos. No se autoaprueba ni se
fusiona desde esta rama. Los commits posteriores a `86c7cb8` solo actualizan esta
documentación.

## Alcance implementado

### RF-15 / M7 — administración de contenido y usuarios

- Migración `V9__administracion_contenido_rbac.sql`: `familia.orden`,
  `norma.orden`, `apartado.descripcion` y tabla `administracion_auditoria`.
- API `/api/v1/admin/**`:
  - Familias: listar, crear, consultar, actualizar y eliminar solo si no tiene normas.
  - Normas: listar con inactivas, crear, consultar, actualizar y baja lógica.
  - Apartados: listar, crear, actualizar y baja lógica.
  - Ítems: listar, crear, actualizar y baja lógica con trazabilidad.
  - Usuarios: listar/filtrar, crear, consultar, actualizar, activar/desactivar y baja lógica.
  - Auditoría: consulta de eventos recientes.
- Validaciones de servidor: unicidad de código/correo/orden, enlace HTTPS,
  fecha de verificación obligatoria, estados cerrados, contraseña de 12+
  caracteres y 72 bytes UTF-8.
- Protección del último administrador y de la auto-baja.
- Auditoría básica por actor, acción, recurso e identificador; sin secretos.
- UI `/administracion` con pestañas de usuarios, familias, normas, apartados e
  ítems y auditoría. Una familia nueva es visible en el catálogo público sin
  recompilar.

### RBAC real

- `SecurityConfig` restringe `/api/v1/admin/**` a `ROLE_ADMINISTRADOR`;
  `AdminCatalogController` y `AdminUserController` repiten la restricción con
  `@PreAuthorize`.
- Se conservan las reglas existentes de organizaciones, evaluaciones, evidencias
  y reportes. No se ocultaron rutas inseguras para “pasar” pruebas.
- Pruebas: administrador permite; evaluador/consultor 403; anónimo 401. La API de
  usuario no devuelve hash; el login del usuario recién creado funciona y la
  desactivación impide el login.

### RNF-03 / RNF-07 — accesibilidad

- Enlace «Saltar al contenido principal» y foco visible.
- Foco programático y `document.title` al navegar en la SPA.
- Pestañas accesibles con `role="tablist"`, flechas/Home/End y paneles
  etiquetados.
- Formularios con `label`, `aria-invalid`, `aria-describedby` y errores
  `role="alert"`; mensajes de éxito `role="status"`.
- Tablas con `caption` y `scope`; estados de carga, vacío y error.
- Rejillas de administración que colapsan a una columna y tablas con
  desplazamiento local.
- Se preservó RNF-01: marcar un ítem desde la ficha sigue por debajo de tres
  clics; no se cambió el umbral.

### CI y seguridad

- `.github/workflows/ci.yml`:
  - Backend `./mvnw -B verify` (H2 y PostgreSQL/Testcontainers).
  - Frontend `npm ci`, lint, pruebas y build.
  - Validación OpenAPI con `scripts/validar-contrato.py`.
  - Gitleaks sobre contenido e historia (`fetch-depth: 0`), Trivy
    (vulnerabilidades/secretos/misconfig); `npm audit` revisa el lockfile. La
    revisión de cambios de dependencias de GitHub no se ejecuta porque el
    gráfico de dependencias no está habilitado y la cuenta no es administradora.
  - Política de archivos prohibidos (`.env`, claves, certificados).
- Se documenta que el antiguo `secret-scan` solo rechazaba nombres de archivo;
  ahora hay escaneo de contenido e historia. No se anuncia “cero
  vulnerabilidades”: el resultado debe verse en la ejecución del PR.
- Se excluyó `UserDetailsServiceAutoConfiguration` para eliminar la contraseña
  aleatoria de Spring anotada en #52.
- `deploy/verificar-despliegue.sh` comprueba salud, recarga SPA, login y
  RBAC sin imprimir secretos.
- Frontend servido por `nginx-unprivileged` en 8080; cabeceras CSP/XFO/nosniff/
  Referrer-Policy/Permissions-Policy; Spring añade `Cache-Control: no-store` en `/api/`.

## Resultados ejecutados en este equipo

Entorno: Linux, OpenJDK 27 ejecutando el proyecto con `java.version=21`,
Docker 29, PostgreSQL 16 real, Node 26/npm 12. Fecha: 2026-12-12.

| Verificación | Comando | Resultado |
|---|---|---|
| Backend completo | `cd backend && ./mvnw -B test` | 113 pruebas, 0 fallos, 0 errores, 0 omitidas |
| Administración | `./mvnw -Dtest=AdminApiIntegrationTest test` | 4 pruebas, 0 fallos |
| Frontend | `cd frontend && npm test` | 132 pruebas, 13 archivos |
| Lint | `npm run lint` | salida 0; 19 advertencias (efectos/setState y pruebas), sin errores |
| Build | `npm run build` | TypeScript y Vite correctos |
| Contratos | `python3 scripts/validar-contrato.py` | 3 documentos, `$ref` y `operationId` válidos |
| HTTP real | `python3 /tmp/.../evidencia_http.py` | 19/19 comprobaciones |
| Navegador | Chromium 136 headless, 1440×900 y 390×844 | 11/11 comprobaciones; sin desbordamiento |
| CRUD real por UI | Chromium 136, backend y PostgreSQL reales | 4/4: familia, usuario, norma y persistencia |
| Trivy local | `aquasec/trivy:0.59.1 fs` | Detectó AVD-DS-0002 en el Dockerfile; se añadió `USER 101` y la reejecución quedó sin HIGH/CRITICAL |
| Gitleaks local | `zricethezav/gitleaks:v8.24.0 dir` | Solo el `deploy/.env` local ignorado; fixtures sintéticos en allowlist |
| Imagen frontend | `docker build frontend` + nginx aislado | Build OK; `/healthz` 200, `/administracion` 200 con SPA, cabeceras presentes |
| Despliegue | `deploy/verificar-despliegue.sh` | Script listo; ejecución dentro de Compose pendiente de repetir en el equipo de entrega |

Evidencia versionada:

- [`evidence/s3-jonathan/evidencia-http.json`](evidence/s3-jonathan/evidencia-http.json):
  19 comprobaciones reales con códigos HTTP, contenido creado, 401/403/409/400 y
  auditoría. No contiene tokens ni contraseñas.
- [`evidence/s3-jonathan/browser-evidence.json`](evidence/s3-jonathan/browser-evidence.json):
  11 comprobaciones de navegador (login, ruta administrativa, pestañas por
  teclado, enlace de salto, contraste AA representativo, overflow en escritorio
  y móvil, RBAC de interfaz). Incluye la nota de que los 401 de consola son del
  refresh inicial sin sesión.
- [`evidence/s3-jonathan/admin-desktop.png`](evidence/s3-jonathan/admin-desktop.png),
  [`admin-mobile.png`](evidence/s3-jonathan/admin-mobile.png) y
  [`rbac-evaluador.png`](evidence/s3-jonathan/rbac-evaluador.png): capturas reales
  de Chromium.
- [`evidence/s3-jonathan/browser-crud-evidence.json`](evidence/s3-jonathan/browser-crud-evidence.json)
  y [`admin-crud.png`](evidence/s3-jonathan/admin-crud.png): creación real de
  familia, usuario y norma desde la interfaz, con persistencia tras recargar.
- [`evidence/s3-jonathan/security-local.json`](evidence/s3-jonathan/security-local.json):
  ejecución local de Trivy, Gitleaks y `npm audit`, incluido el hallazgo HIGH
  corregido en el Dockerfile y sus límites.
- [`evidence/s3-jonathan/deployment-evidence.json`](evidence/s3-jonathan/deployment-evidence.json):
  build de la imagen nginx no privilegiada, `/healthz`, fallback SPA y cabeceras
  de seguridad comprobadas con Docker.
- [`../../api/openapi-admin-implemented.yaml`](../../api/openapi-admin-implemented.yaml):
  contrato implementado de administración (12 rutas, 25 operaciones).
- [`../../manual-administrador/MANUAL-ADMINISTRADOR.md`](../../manual-administrador/MANUAL-ADMINISTRADOR.md):
  manual de administrador.

## Archivos principales

- Backend: `admin/` (controladores, servicios, DTOs, auditoría y excepciones),
  `SecurityConfig`, `UsuarioRepository`, `IsoGuiaApplication`,
  `V9__administracion_contenido_rbac.sql`, `schema-h2.sql`.
- Frontend: `src/admin/` (`AdminPage`, paneles, API, estilos, pruebas), `App.tsx`,
  `layout/Layout.tsx`, `index.css`.
- Pruebas: `AdminApiIntegrationTest`, `AdminPage.test.tsx`, ajuste de
  `CatalogIntegrationTest` por las columnas nuevas.
- CI/despliegue: `.github/workflows/ci.yml`, `deploy/README.md`,
  `deploy/verificar-despliegue.sh`, `deploy/nginx.conf`, `frontend/Dockerfile`,
  `deploy/docker-compose.yml`.
- Contrato y documentación: `docs/api/openapi-admin-implemented.yaml`,
  `docs/api/README.md`, `docs/evidencias-iso29110/ARQ-01-arquitectura.md`,
  `docs/manual-administrador/`, este documento.

## Limitaciones declaradas

- La verificación de contraste es automatizada sobre elementos representativos y
  el recorrido de teclado se comprobó con Chromium; no es una auditoría manual
  completa con lector de pantalla real (NVDA/VoiceOver).
- Trivy local no resolvió todas las versiones hijas del POM; la auditoría de
  dependencias completa se ejecuta en CI y su resultado se consulta en el PR.
  No se declara “cero vulnerabilidades”.
- El contenido creado en la evidencia es sintético y no sustituye el inventario
  normativo de las 14 partes ni acredita conformidad ISO.
- El despliegue Compose no se reconstruyó completo en esta sesión; el script de
  verificación y los cambios de imagen/nginx están listos para ejecutarse.
- La revisión de Erick/Carlos, el PR y el merge a `develop` siguen pendientes.

## Guion breve para la exposición

1. Iniciar sesión como administrador; mostrar `/administracion`.
2. Crear una familia y una norma; abrir `/biblioteca` y comprobar que aparece sin
   recompilar.
3. Crear un apartado y un ítem; abrir el checklist público.
4. Entrar como evaluador e intentar `/administracion`: la UI redirige y la API
   responde 403 (mostrar la comprobación de evidencia).
5. Mostrar la pestaña Auditoría y el mensaje de auto-baja rechazada.
6. Cerrar con el pipeline: pruebas, contrato y escáneres; declarar las
   limitaciones y el gate J.
