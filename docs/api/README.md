# API: contrato de planificación y estado real

## Fuente

`openapi.yaml` es una copia del contrato de Spec Kit en
`../specs/001-iso-guia-29110/contracts/openapi.yaml` respecto a la raíz del repositorio local.
La fuente de planificación está fuera del repositorio de aplicación. Al cambiar el contrato,
actualizar ambos archivos mediante revisión; esta copia hace accesible la referencia al equipo.

## Estado al revisar PR #44

El contrato describe el objetivo, NO endpoints ya disponibles. El backend de la base técnica
incluye configuración de seguridad y healthcheck de Actuator; las migraciones y catálogo se
han integrado en develop. No existen aún controladores funcionales de login, catálogo u organizaciones.
La interfaz de #9 usa usuarios sintéticos: no es autenticación JWT ni autorización del servidor.

## Autenticación prevista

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

- #9 / #44: UI, sesión demo, navegación y rutas por rol.
- #45: diseño visual reutilizable, a cargo de Jonathan; puede avanzar sin API.
- #46: implementación JWT e integración real; pendiente, a cargo de Erick.
- #12: biblioteca, buscador y mapa; el contrato de catálogo también es planificación.

La validación de permisos debe realizarse en backend cuando se implemente #46.
