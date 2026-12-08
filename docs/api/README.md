# API: contrato de planificación y estado real

## Fuente

`openapi.yaml` es una copia del contrato de Spec Kit en
`../specs/001-iso-guia-29110/contracts/openapi.yaml` respecto a la raíz del repositorio local.
La fuente de planificación está fuera del repositorio de aplicación. Al cambiar el contrato,
actualizar ambos archivos mediante revisión; esta copia hace accesible la referencia al equipo.

## Estado de esta rama — implementación #46

La autenticación `/auth/login`, `/auth/refresh`, `/auth/logout` y `/auth/me` está
implementada en esta rama, junto con su integración frontend real. La evidencia
central está en [AUTH-INTEGRACION-REAL.md](../testing/AUTH-INTEGRACION-REAL.md).
No equivale a integración en `develop` hasta que otro integrante revise y se
fusione el PR. Las demás secciones de `openapi.yaml` siguen siendo planificación
salvo evidencia específica del módulo; disponer del contrato NO crea endpoints.
Catálogo y organizaciones no se declaran entregados por esta rama de autenticación.
La implementación preparatoria de #10 (`/organizations` y pantalla real) vive en la
rama `feature/erick-organizations`; su evidencia está en
[ORGANIZACIONES-S2](../testing/ORGANIZACIONES-S2.md). No se considera integrada ni
desbloquea #13 hasta revisión e integración en `develop`.

## Antecedente: revisión de PR #44

En #44 solo existían healthcheck, migraciones y datos del catálogo, sin controladores
funcionales de login, catálogo u organizaciones. La interfaz #9 utilizaba usuarios
sintéticos. #46 sustituye ese flujo demo por JWT y autorización del servidor.

## Contrato de autenticación

Base: `http://localhost:8080/api/v1`.

- `POST /auth/login`: esquema LoginRequest (`email`, `password`), respuesta LoginResponse.
- `POST /auth/refresh`: renovación con cookie de refresh HttpOnly.
- `POST /auth/logout`: revocación y eliminación de cookie.
- `GET /auth/me`: usuario autenticado.

Las rutas protegidas usarán el encabezado HTTP Authorization con esquema Bearer y el access token JWT devuelto por el login.
Errores previstos: `application/problem+json`; ver los esquemas y códigos del contrato.
No implementar contra `/api/auth/login`: esa ruta informal del PR no coincide con Spec Kit.
No usar un token simulado para validar endpoints reales.

## Seguimiento

- #9 / #44: UI y demostración histórica; #46 sustituye su autenticación simulada.
- #45: diseño visual reutilizable, a cargo de Jonathan.
- #46: JWT e integración real implementados en esta rama; revisión/merge pendientes.
- #10: organizaciones, entrega separada a cargo de Erick; bloqueada por #46.
- #12: biblioteca, buscador y mapa, incluida API de lectura; pendiente de sus dependencias.

La autorización se valida en el backend; ocultar botones en frontend no constituye seguridad.
Consultar [las dependencias del Sprint 2](../coordination/SPRINT-2-DEPENDENCIAS.md).
