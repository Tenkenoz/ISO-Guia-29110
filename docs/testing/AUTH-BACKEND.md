# Autenticación backend — issue #46

Estado: implementación completa y probada en el worktree
`/home/erickobando/.hermes/cache/scratch/iso-s2-erick/auth`.
Alcance: sólo `backend/` y este documento. No se modificó frontend, `deploy/` ni
documentación raíz compartida.

## Contrato implementado

Base: `/api/v1`. Nombres JSON en camelCase, errores `application/problem+json`.

| Método | Ruta | Entrada | Salida | Seguridad |
|---|---|---|---|---|
| POST | `/api/v1/auth/login` | `LoginRequest` (`email`, `password`) | `LoginResponse` + cookie `refresh_token` | Público |
| POST | `/api/v1/auth/refresh` | Cookie `refresh_token` | `TokenResponse` + cookie rotada | Público con cookie |
| POST | `/api/v1/auth/logout` | Bearer + cookie | `204` y cookie eliminada | Bearer |
| GET | `/api/v1/auth/me` | Bearer | `UserDetail` | Bearer |

`LoginResponse` contiene `accessToken`, `tokenType="Bearer"`, `expiresIn` y
`user` (`UserSummary`). `UserDetail` agrega `active`, `lastLoginAt` y
`createdAt`. Los roles son `ADMINISTRADOR`, `EVALUADOR` y `CONSULTOR`, conforme
a `docs/api/openapi.yaml` y a la matriz de `ARQ-01-arquitectura.md` §4.2.

El principal autenticado reutilizable es
`ec.edu.espe.isoguia.auth.security.AuthenticatedUser`; expone `getId()`,
`getRol()`, `getNombre()` y las autoridades `ROLE_*` para el futuro módulo de
organizaciones.

## Variables de entorno

| Variable | Obligatoria | Valor por defecto | Uso |
|---|---|---|---|
| `AUTH_JWT_SECRET` | Sí en producción | sin valor | Secreto HS256; mínimo 32 bytes. El arranque falla si falta o es corto. |
| `AUTH_JWT_ISSUER` | No | `iso-guia` | Emisor verificado en cada token. |
| `AUTH_ACCESS_TOKEN_TTL` | No | `PT30M` | Vigencia del access token (ISO-8601). |
| `AUTH_REFRESH_TOKEN_TTL` | No | `P30D` | Vigencia del refresh token. |
| `AUTH_REFRESH_COOKIE_SECURE` | No | `true` | `Secure` de la cookie. **En local por HTTP debe ponerse `false` explícitamente.** |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:5173` | Allowlist exacta separada por comas; se usa con credenciales. |
| `AUTH_DEMO_ENABLED` | No | `false` | Habilita usuarios demo. |
| `AUTH_DEMO_PASSWORD` | Con demo | sin valor | Contraseña de los usuarios demo; mínimo 12 caracteres. |

Desarrollo local por HTTP (ejemplo, sin secretos reales):

```bash
export AUTH_JWT_SECRET="$(openssl rand -base64 48)"
export AUTH_REFRESH_COOKIE_SECURE=false
export CORS_ALLOWED_ORIGINS=http://localhost:5173
# Opcional, sólo si se necesitan usuarios de demostración:
# export AUTH_DEMO_ENABLED=true
# export AUTH_DEMO_PASSWORD='UnaClaveLocalLarga123'
```

Los usuarios demo se crean únicamente con `AUTH_DEMO_ENABLED=true` y una
contraseña provista de al menos 12 caracteres:
`admin@demo.local`, `evaluador@demo.local` y `consultor@demo.local`. No hay
contraseña, secreto ni dato personal por defecto.

## Decisiones de seguridad

- JWT HS256 firmado y verificado con **Nimbus JOSE JWT 10.9.1** (librería JOSE
  mantenida); no hay criptografía propia.
- Cada petición Bearer verifica firma, algoritmo, emisor y expiración, y luego
  recarga el `usuario` activo desde la base; un usuario inactivo o eliminado
  pierde acceso de inmediato.
- Contraseñas con `BCryptPasswordEncoder(12)`.
- Login normaliza el correo (trim + minúsculas), valida formato y responde
  `401` uniforme para credenciales inválidas o usuario inactivo, sin enumerar
  cuentas.
- Entradas malformadas o inválidas responden `400` con `ProblemDetail`.
- `401`/`403` se escriben como RFC 7807 sin incluir correo, token ni detalle
  interno.
- API stateless con Bearer. No se usa sesión HTTP.
- Refresh token: 32 bytes de `SecureRandom` (>= 256 bits), sólo se guarda su
  SHA-256 en `token_refresco.token_hash`. La rotación usa un `UPDATE`
  condicional atómico; el replay del token anterior responde `401`.
- Cookie `refresh_token`: `HttpOnly`, `SameSite=Strict`,
  `Path=/api/v1/auth`; `Secure` configurable con valor por defecto `true`.
- CSRF de cookie: además de `SameSite=Strict`, toda petición con `Origin`
  debe coincidir exactamente con `CORS_ALLOWED_ORIGINS`; CORS usa la misma
  allowlist exacta y `Access-Control-Allow-Credentials: true`.
- Rutas públicas: health/info de Actuator y, para el catálogo futuro de sólo
  lectura, `GET /api/v1/families`, `/api/v1/catalog/map`, `/api/v1/standards`,
  `/api/v1/standards/*` y `/api/v1/standards/*/checklist`. Cualquier otra ruta
  no autenticada/desconocida queda denegada.
- `/api/v1/test/**` está reservado al classpath de pruebas para verificar 403
  por rol; no tiene controlador en el artefacto de producción.

## Base de datos

No se editó `V1__esquema_inicial.sql`. Se agregó
`backend/src/main/resources/db/migration/V2__autenticacion_refresh.sql`:

- `usuario.ultimo_acceso TIMESTAMP WITH TIME ZONE`.
- Tabla `token_refresco` con `usuario_id`, `token_hash` único, `creado_en`,
  `expira_en`, `revocado_en`, `reemplazado_por`, FK a `usuario` e índices.
- Restricción `expira_en > creado_en`.

Las pruebas H2 usan `src/test/resources/schema-h2.sql` con las mismas columnas
del módulo; la migración Flyway real se valida en PostgreSQL con Testcontainers.

## Pruebas

Comandos ejecutados (desde `backend/`, sin builds Maven paralelos):

```bash
export MAVEN_OPTS=-Xmx384m
./mvnw -B -Dtest=AuthFlowIntegrationTest,JwtServiceTest test
./mvnw -B test
```

Notas del entorno de ejecución: el host sólo tenía JRE 21, sin `javac`. Se
extrajo `openjdk-21-jdk-headless` en
`/home/erickobando/.hermes/cache/scratch/iso-s2-erick/tools/jdk/merged` y se
usó `JAVA_HOME` apuntando allí. Además, algunos directorios de
`~/.m2/repository` eran de root; se usó una copia escribible en
`/home/erickobando/.hermes/cache/scratch/iso-s2-erick/m2repo` mediante
`-Dmaven.repo.local`. No se instaló ni cambió el stack del proyecto.

Evidencia TDD:

| Fase | Log | Resultado real |
|---|---|---|
| RED inicial | `/home/erickobando/.hermes/cache/scratch/iso-s2-erick/logs/red-auth-01.log` | `BUILD FAILURE`: los tests no compilaban porque no existían `Usuario`, `TokenRefresco`, `JwtService`, etc. |
| GREEN focalizado | `/home/erickobando/.hermes/cache/scratch/iso-s2-erick/logs/green-auth-05.log` | `Tests run: 18, Failures: 0, Errors: 0` |
| GREEN completo | `/home/erickobando/.hermes/cache/scratch/iso-s2-erick/logs/full-backend-01.log` | `Tests run: 28, Failures: 0, Errors: 0`, `BUILD SUCCESS`, incluida migración V2 en PostgreSQL Testcontainers |
| GREEN final tras limpieza | `/home/erickobando/.hermes/cache/scratch/iso-s2-erick/logs/full-backend-final3.log` | `Tests run: 29, Failures: 0, Errors: 0`, `BUILD SUCCESS` |

Clases de prueba:

- `AuthFlowIntegrationTest` (15): login, normalización, cookie, `/me`,
  refresh con rotación y replay 401, expiración, usuario inactivo, logout,
  credenciales inválidas, 400 malformado, rutas públicas/desconocidas,
  403 por rol, Origin/CORS, JWT inválido y baja de usuario tras el login.
- `JwtServiceTest` (5): firma/verificación, emisor, secreto, expiración,
  malformado y requisito de 256 bits.
- `DemoUsersInitializerTest` (1): usuarios demo sólo con bandera y contraseña.
- `MigracionInicialTest` (7): además de V1, verifica V2, `token_refresco` y
  `usuario.ultimo_acceso` en PostgreSQL 16.
- `IsoGuiaApplicationTests` (1): contexto completo.

## Bloqueos y pendientes

- No hay bloqueos funcionales. La aprobación final de seguridad corresponde al
  coordinador.
- El contenedor Windows y los demás contenedores del host no se tocaron.
- Los cambios quedan sin commit, según lo indicado.
