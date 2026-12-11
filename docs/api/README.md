# API: contrato de planificación y estado real

## Fuente

`openapi.yaml` es una copia del contrato de Spec Kit en
`../specs/001-iso-guia-29110/contracts/openapi.yaml` respecto a la raíz del repositorio local.
La fuente de planificación está fuera del repositorio de aplicación. Al cambiar el contrato,
actualizar ambos archivos mediante revisión; esta copia hace accesible la referencia al equipo.

## Estado de esta rama

La rama `feature/sebastian-evaluation-checklist` parte de `develop` sincronizada e
implementa el flujo inicial de checklist/evaluación. Autenticación, organizaciones
y lectura del catálogo ya estaban integradas en `develop`. El contrato de esta copia
se actualiza para reflejar las rutas entregadas en Issue #13; las rutas de evidencia,
acciones de mejora, cierre, métricas e informes siguen siendo planificación.

`GET /standards/{standardId}/checklist` devuelve apartados ordenados y sus ítems.
`GET/POST /assessments`, `GET /assessments/{assessmentId}` y
`GET/PUT /assessments/{assessmentId}/responses` permiten crear, consultar y guardar
respuestas C/P/NC/NA. Evaluador y responsable provienen del usuario autenticado; el
servidor asigna las fechas. El evaluador consulta solo sus evaluaciones y el
administrador puede consultar todas.

Los fixtures de `backend/src/main/resources/db/demo` son ejemplos sintéticos
explícitamente NO NORMATIVOS. Solo se cargan al activar el perfil Spring `demo` y
no se incluyen en la ubicación Flyway predeterminada.

### Ejecución local

Con PostgreSQL iniciado y el backend configurado según `backend/README.md`, iniciar
la API con Java 21. Para disponer de los ítems sintéticos de prueba, activar el
perfil adicional `demo` (`SPRING_PROFILES_ACTIVE=demo`). Flyway carga esos registros
solo en ese perfil. Si también se necesitan usuarios locales, se puede activar el
inicializador existente con `AUTH_DEMO_ENABLED=true` y una
`AUTH_DEMO_PASSWORD` de al menos 12 caracteres; el usuario evaluador queda en
`evaluador@demo.local`. En la interfaz, abrir `/evaluaciones`, escoger una
organización y la norma `29110-5-1-2`, iniciar y guardar las respuestas.

La ejecución de pruebas del backend es `./mvnw test`; el frontend usa `npm ci`,
`npm run build` y `npm test -- --run` desde `frontend/`.

## Antecedentes de integración

El backend utiliza JWT real y autorización del servidor. Las dependencias #46
(autenticación), #10 (organizaciones) y #12 (catálogo) están integradas en develop;
la sincronización de rama y sus detalles constan en el historial Git.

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

## Alcance fuera de Issue #13

La implementación no congela una instantánea del checklist al crear la evaluación,
no calcula porcentaje/estado, no finaliza ni reabre evaluaciones,
no gestiona evidencias o acciones de mejora y no incluye métricas/reportes. La
estructura disponible es norma → apartado → ítem; procesos/actividades separados no
están modelados en la base de datos integrada. El catálogo normativo completo se
mantiene como trabajo del Issue #20.

La autorización se valida en el backend; ocultar botones en frontend no constituye seguridad.
Consultar [las dependencias del Sprint 2](../coordination/SPRINT-2-DEPENDENCIAS.md).
