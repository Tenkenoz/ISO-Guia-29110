# Despliegue local reproducible — ISO-Guía 29110

Este directorio contiene el despliegue con Docker Compose. Los secretos viven en
`deploy/.env`, que está ignorado por Git; **no se versiona ni se comparte**.

## 1. Preparación

```bash
cp deploy/.env.example deploy/.env
openssl rand -hex 32   # pega el resultado SOLO en AUTH_JWT_SECRET
```

Edita `deploy/.env` y define al menos:

- `POSTGRES_PASSWORD` y `DB_PASSWORD` (pueden coincidir en local).
- `AUTH_JWT_SECRET` con 32 bytes o más.
- `CORS_ALLOWED_ORIGINS` con el origen real del frontend.
- `AUTH_REFRESH_COOKIE_SECURE=false` solo para HTTP local; `true` con HTTPS.

## 2. Usuario de prueba para el docente

La aplicación **no** trae credenciales fijas. Para habilitar cuentas sintéticas
de demostración, en `deploy/.env`:

```dotenv
AUTH_DEMO_ENABLED=true
AUTH_DEMO_PASSWORD=UnaClaveLocalDe12OMas
```

Al arrancar se crean, si no existen, tres cuentas sin datos personales reales:

| Rol | Correo |
|---|---|
| Administrador | `admin@demo.local` |
| Evaluador | `evaluador@demo.local` |
| Consultor | `consultor@demo.local` |

La contraseña es la definida en `AUTH_DEMO_PASSWORD`; no se escribe en Git ni en
la documentación. En producción `AUTH_DEMO_ENABLED=false` y las cuentas se crean
desde la pantalla de Administración por un administrador real.

## 3. Arranque

```bash
docker compose --env-file deploy/.env -f deploy/docker-compose.yml up --build -d
docker compose --env-file deploy/.env -f deploy/docker-compose.yml ps
```

Servicios:

- Frontend (nginx no privilegiado en 8080 interno): `http://localhost:5173`
- Backend (usuario no-root): `http://localhost:8080`
- PostgreSQL 16 con volumen `db_data`.
- Evidencias privadas en el volumen `evidence_data`, fuera del web root.

## 4. Verificación real

No basta con que los contenedores digan `healthy`. Ejecuta:

```bash
./deploy/verificar-despliegue.sh
```

El script comprueba, sin imprimir secretos:

1. `/actuator/health` del backend responde `UP`.
2. El frontend responde y la ruta profunda `/administracion` devuelve el SPA
   (recarga sin 404).
3. Si `AUTH_DEMO_ENABLED=true`, inicia sesión como administrador, consulta
   `/auth/me`, crea/consulta la API administrativa y verifica que el evaluador
   recibe 403 en `/admin/users`.
4. Sin sesión, `/admin/users` responde 401.

## 5. Endurecimiento incluido

- Backend con usuario `isoguia` (UID 10001), no root.
- Frontend con `nginx-unprivileged`; ya no escucha en el puerto 80 como root.
- Cabeceras `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`,
  `Permissions-Policy` y CSP en nginx.
- `Cache-Control: no-store` en `/api/`, emitido por Spring Security.
- Fallback SPA con `try_files`; las rutas de React sobreviven recarga.
- Cookie de refresh `HttpOnly`, `SameSite=Strict` y ruta `/api/v1/auth`.
- Validación exacta de `Origin` en el backend; CORS sin comodines con credenciales.
- Errores de validación sin reflejar valores rechazados (p. ej. contraseñas).
- La contraseña aleatoria de Spring Boot ya no se genera: se excluyó
  `UserDetailsServiceAutoConfiguration` porque la autenticación es JWT propia.

## 6. Parada y datos

```bash
docker compose --env-file deploy/.env -f deploy/docker-compose.yml down
# Conserva volúmenes. Para borrar datos locales:
# docker compose --env-file deploy/.env -f deploy/docker-compose.yml down -v
```

No se declara una auditoría de vulnerabilidades ejecutada en este equipo. El
pipeline de CI define Gitleaks, Trivy y la revisión de dependencias; sus
resultados reales deben consultarse en la ejecución del PR.
