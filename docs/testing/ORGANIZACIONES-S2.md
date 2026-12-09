# Organizaciones — Sprint 2 (#10)

Fecha de ejecución: 2026-12-08. Rama de trabajo: `feature/erick-organizations`
(sobre la corrección de autenticación `ba7b623`). Esta evidencia es preparación
privada; **no** declara la issue Ready, no sustituye la revisión de otro integrante
y no desbloquea a los equipos dependientes.

## Alcance implementado

API real `GET/POST /api/v1/organizations` y `GET/PUT/DELETE
/api/v1/organizations/{id}` con autenticación JWT existente, más la pantalla
`/organizaciones` integrada en la navegación autenticada.

- Contrato exacto camelCase: `id`, `name`, `teamSize`, `targetProfile`, `active`,
  `version`, `createdAt`, `updatedAt`.
- `OrganizationPage`: `content`, `page`, `size`, `totalElements`, `totalPages`.
- `targetProfile`: `ENTRADA`, `BASICO`, `INTERMEDIO`, `AVANZADO`.
- Validaciones: nombre recortado no vacío y máximo 200; `teamSize` entero 1..10000;
  `page >= 0`; `size` 1..100; perfil del catálogo.
- Búsqueda `q` por nombre, paginación y `includeInactive` sólo para ADMINISTRADOR.
- Lectura para los tres roles. Crear/editar: ADMINISTRADOR y EVALUADOR. Desactivar:
  sólo ADMINISTRADOR. Las pruebas negativas cubren 401 y 403.
- `DELETE` es baja lógica: conserva la fila y el historial de evaluaciones.
- `version` opcional en `PUT`; si se envía y no coincide devuelve 409, y `@Version`
  protege la concurrencia real.
- Errores `application/problem+json` (RFC 7807) sin mensajes SQL/JDBC.

## Migración

`backend/src/main/resources/db/migration/V3__organizaciones.sql` (aditiva; V1/V2
no se editaron):

- `organizacion.nombre` a `VARCHAR(200)`.
- `organizacion.version BIGINT NOT NULL DEFAULT 0`.
- Índices de actividad y nombre.
- `creado_en`/`actualizado_en` de V1 se reutilizan para `createdAt`/`updatedAt`.

El esquema H2 de pruebas se actualizó al equivalente V3. La migración real se
validó con Flyway sobre PostgreSQL 16 en Testcontainers.

## Ejecución TDD

### Backend

RED inicial: `OrganizationIntegrationTest` se escribió antes de la implementación.
La primera ejecución falló porque la tabla `organizacion` no existía en el esquema
H2 de pruebas (12 errores). Después de crear la migración/entidad, aparecieron dos
fallos de comportamiento reales: precisión de `createdAt` y aceptación de
`teamSize: 1.5`. Se corrigieron truncando marcas de tiempo a microsegundos y
recibiendo `teamSize` como `BigDecimal` con validación de entero.

Comando:

```sh
cd backend
JAVA_HOME=/home/erickobando/.hermes/cache/scratch/iso-s2-erick/tools/jdk/merged \
MAVEN_OPTS=-Xmx384m ./mvnw \
  -Dmaven.repo.local=/home/erickobando/.hermes/cache/scratch/iso-s2-erick/m2repo \
  -DargLine=-Xmx384m test
```

GREEN final: **46 pruebas, 0 fallos, 0 errores, 0 omitidas**.

| Clase | Pruebas | Resultado |
|---|---:|---|
| `OrganizationIntegrationTest` | 13 | OK |
| `OrganizationPostgresIntegrationTest` | 2 | OK |
| `AuthFlowIntegrationTest` | 16 | OK |
| `MigracionInicialTest` | 7 | OK |
| `JwtServiceTest` | 5 | OK |
| `RefreshUserRaceTest` | 1 | OK |
| `DemoUsersInitializerTest` | 1 | OK |
| `IsoGuiaApplicationTests` | 1 | OK |

Cobertura funcional de `OrganizationIntegrationTest`:

- login real -> crear -> consultar -> listar/buscar/paginar -> actualizar -> eliminar;
- los tres roles, 401 anónimo, 403 por rol e `includeInactive`;
- validación 400 de nombre, tamaño, perfil, cuerpo malformado y paginación;
- nombre de 200 caracteres y recorte de extremos;
- 404 de recurso inexistente; 409 por versión obsoleta y `version` opcional;
- organización inactiva oculta en detalle/listado para no administradores;
- baja lógica con persistencia de la fila y versión incrementada;
- comprobación SQL de los campos persistidos y del contrato inglés.

`OrganizationPostgresIntegrationTest` valida V3 en Flyway/PostgreSQL real,
columnas `nombre`/`version`/auditoría y que una evaluación existente sobrevive a
la baja lógica de su organización.

### Frontend

RED inicial: `OrganizationsPage.test.tsx` falló antes de existir el módulo
(`Failed to resolve import "./OrganizationsPage"`). Tras la primera implementación
se corrigieron dos fallos: nombre accesible duplicado en la búsqueda y validación
nativa del formulario que impedía ejecutar la validación propia (`noValidate`).

Comandos:

```sh
cd frontend
npm ci
npm test
npm run lint
npm run build
```

GREEN final:

- `npm test`: **4 archivos, 63 pruebas, 0 fallos** (8 de organizaciones).
- `npm run lint`: OK (una advertencia informativa de React sobre `setState` en
  efecto; no es error).
- `npm run build`: OK (`tsc -b && vite build`).

Cobertura de pantalla:

- carga, error RFC 7807 y estado vacío;
- listado real con nombre/tamaño/perfil/estado;
- búsqueda y navegación de páginas con recarga desde el servidor;
- etiquetas accesibles de nombre, tamaño y perfil; validación cliente;
- creación con POST real, re-consulta `GET /organizations/{id}` y recarga posterior;
- edición con `version`, re-consulta persistida y recarga;
- mensajes de error del servidor mostrados sin fingir éxito;
- controles de permiso: consultor sólo lectura; evaluador crea/edita; administrador
  también desactiva e incluye inactivas;
- `DELETE` de baja lógica y refresco de lista.

## Archivos cambiados

Backend nuevos:

- `backend/src/main/java/ec/edu/espe/isoguia/organizations/Organization.java`
- `.../OrganizationController.java`
- `.../OrganizationService.java`
- `.../OrganizationRepository.java`
- `.../OrganizationCreateRequest.java`
- `.../OrganizationUpdateRequest.java`
- `.../OrganizationDto.java`
- `.../OrganizationPage.java`
- `.../TargetProfile.java`
- `.../OrganizationExceptionHandler.java`
- `.../OrganizationNotFoundException.java`
- `.../OrganizationConflictException.java`
- `.../OrganizationForbiddenException.java`
- `.../OrganizationValidationException.java`
- `backend/src/main/resources/db/migration/V3__organizaciones.sql`
- `backend/src/test/java/ec/edu/espe/isoguia/organizations/OrganizationIntegrationTest.java`
- `backend/src/test/java/ec/edu/espe/isoguia/organizations/OrganizationPostgresIntegrationTest.java`

Backend modificados (sólo integración necesaria):

- `backend/src/main/java/ec/edu/espe/isoguia/config/SecurityConfig.java`
  (matchers de organizaciones).
- `backend/src/test/resources/schema-h2.sql` (equivalente V3 para pruebas).

Frontend nuevos:

- `frontend/src/organizations/organizationsApi.ts`
- `frontend/src/organizations/OrganizationsPage.tsx`
- `frontend/src/organizations/OrganizationsPage.test.tsx`

Frontend modificados (rutas/enlace/pruebas):

- `frontend/src/App.tsx`
- `frontend/src/layout/Layout.tsx`
- `frontend/src/App.test.tsx` (enlace y ruta de organizaciones).

Documentación:

- `docs/testing/ORGANIZACIONES-S2.md`
- `docs/testing/MATRIZ-DE-TRAZABILIDAD-PRUEBAS.md` (RF-05 preparado, sin declarar
  integrado).
- `docs/api/README.md` (estado preparatorio de #10).

## Resultado y pendientes

| Área | Estado |
|---|---|
| API y persistencia | Implementado y probado |
| Migración V3 PostgreSQL | Aplicada y probada |
| Permisos 401/403 | Probados |
| Validación 400 y 409 | Probados |
| Historial de evaluaciones en baja lógica | Probado en PostgreSQL |
| Pantalla `/organizaciones` | Pruebas unitarias y navegador real aprobados; ver ORGANIZACIONES-INTEGRACION-REAL.md |
| Lint/build frontend | Aprobados |
| Revisión de otro integrante | Pendiente |
| Integración en `develop` y desbloqueo de #13 | Pendiente; no anunciar Ready |

La entrega inicial del trabajador no hizo commit, push ni cambios en GitHub. La
coordinación posterior añadió verificación real, revisión independiente y la
regresión de PUT sobre inactivas. No se modificó el alcance de biblioteca,
evaluaciones, administración ni checklist.
