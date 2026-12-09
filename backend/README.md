# Backend — Sprint 2

## Requisitos y arranque

Se conserva la versión real del proyecto: Spring Boot 4.2.0 y JDK 21 (no solo JRE;
`javac -version` debe funcionar). Usar el Maven Wrapper incluido.

La opción más reproducible está documentada en el README raíz: Docker Compose con
PostgreSQL y variables de `deploy/.env`, archivo local no versionado.

Para ejecutar de forma nativa, configurar en el entorno:

- `DB_URL`: URL JDBC de un PostgreSQL accesible desde el host, por ejemplo
  `jdbc:postgresql://localhost:5432/isoguia` (el hostname `db` de Compose no se
  resuelve automáticamente fuera de su red).
- `DB_USERNAME` y `DB_PASSWORD`: credenciales locales de esa base.
- `AUTH_JWT_SECRET`: secreto aleatorio de al menos 32 bytes, generado localmente;
  por ejemplo mediante `openssl rand -hex 32`. No existe un valor productivo fijo.
- `AUTH_JWT_ISSUER`: por defecto `iso-guia`.
- `AUTH_ACCESS_TOKEN_TTL`: por defecto `PT30M`.
- `AUTH_REFRESH_TOKEN_TTL`: por defecto `P30D`.
- `CORS_ALLOWED_ORIGINS`: lista de orígenes exactos separados por coma; incluir el
  origen real del frontend, sin rutas ni comodín.
- `AUTH_REFRESH_COOKIE_SECURE`: `false` solo para desarrollo HTTP; por defecto
  `true`, requerido en HTTPS de producción.
- `SERVER_PORT`: por defecto `8080`; cambiar si otro proyecto ocupa el puerto.

Desde `backend/`:

```sh
./mvnw spring-boot:run
./mvnw test
./mvnw -DskipTests package
```

Spring Boot no importa automáticamente un archivo `.env` arbitrario: exportar las
variables en la terminal o utilizar Compose, que sí las pasa explícitamente.

## Cuentas sintéticas opt-in

Con `AUTH_DEMO_ENABLED=true` y `AUTH_DEMO_PASSWORD` provista localmente (mínimo 12
caracteres), el arranque crea, si no existen, `admin@demo.local`,
`evaluador@demo.local` y `consultor@demo.local`. Sus roles son ADMINISTRADOR,
EVALUADOR y CONSULTOR respectivamente. Son cuentas de prueba explícitas y no
existe contraseña fija en el código. El inicializador no sobrescribe usuarios
existentes. Desactivar esta opción en producción.

## Autenticación real

Base `/api/v1`; esquemas exactos en `docs/api/openapi.yaml`:

- `POST /auth/login`: `{email,password}` -> accessToken, tokenType, expiresIn, user.
- `POST /auth/refresh`: cookie HttpOnly `refresh_token`, rotada en cada uso.
- `POST /auth/logout`: Bearer válido; revoca la cookie actual y la elimina.
- `GET /auth/me`: Bearer válido; consulta el usuario activo de la base.

La cookie usa Path `/api/v1/auth` y SameSite=Strict. El access token es JWT firmado
HS256 con Nimbus JOSE; solo vive en memoria en el frontend. Los refresh tokens
aleatorios se almacenan como hash, no en texto claro. Las peticiones a usuarios
inactivos o tokens inválidos fallan con 401; permisos insuficientes con 403.
Errores de API y seguridad utilizan `application/problem+json`.

Logout revoca el refresh actual, no todos los JWT de acceso emitidos: estos son
stateless y duran hasta su expiración; el cliente elimina su copia en memoria.
No registrar ni compartir tokens, cookies, contraseñas o secretos al recopilar
evidencia.

## Migraciones y pruebas

Las migraciones Flyway aplicadas no se editan. #46 añade V2 para refresh tokens y
último acceso. Los tests incluyen el flujo HTTP autenticado con H2 y las
migraciones reales en PostgreSQL mediante Testcontainers; las pruebas de este
último requieren Docker accesible.

Resultados reproducibles y alcance en `docs/testing/AUTH-BACKEND.md` y
`docs/testing/AUTH-FRONTEND.md`. La existencia de código en una rama no demuestra
que esté integrado: revisar las dependencias del Sprint 2 antes de anunciar Ready.
