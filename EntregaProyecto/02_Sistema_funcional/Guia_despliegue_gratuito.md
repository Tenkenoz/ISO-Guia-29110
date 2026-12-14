# Despliegue gratuito de ISO-Guía 29110

Este procedimiento usa Render Free para el servicio web y el proyecto PostgreSQL de Supabase Free. Render no ofrece disco persistente en el plan gratuito; por eso la versión publicada puede usar `EVIDENCE_STORAGE_MODE=database` después de integrar el registro de cambio. Los adjuntos quedan en PostgreSQL, protegidos por la autorización de la aplicación y limitados a 10 MiB.

## Supabase

1. Crear el proyecto `iso-guia-29110` en el plan Free.
2. Conservar la contraseña fuera de GitHub y del informe.
3. Copiar la cadena de conexión PostgreSQL desde **Connect → Transaction pooler**. Usar la cadena del pooler y sustituir únicamente el marcador de contraseña en el entorno de Render.
4. Ejecutar el backend con `DB_URL`, `DB_USERNAME=postgres.<project-ref>` y `DB_PASSWORD` como variables protegidas. Flyway crea las tablas al arrancar.

## Render

Configurar el servicio desde el repositorio público `Tenkenoz/ISO-Guia-29110`:

- Root Directory: `backend`
- Dockerfile Path: `./Dockerfile`
- Instance Type: `Free`
- Health check: `/actuator/health`

Variables obligatorias:

```text
DB_URL=jdbc:postgresql://<pooler-host>:5432/postgres
DB_USERNAME=postgres.<project-ref>
DB_PASSWORD=<contraseña-de-Supabase>
AUTH_JWT_SECRET=<secreto-aleatorio-de-al-menos-32-bytes>
AUTH_JWT_ISSUER=iso-guia
CORS_ALLOWED_ORIGINS=<origen-del-frontend>
EVIDENCE_STORAGE_MODE=database
EVIDENCE_STORAGE_PATH=/var/lib/isoguia/evidence
AUTH_REFRESH_COOKIE_SECURE=true
AUTH_DEMO_ENABLED=true
AUTH_DEMO_PASSWORD=<contraseña-demo-larga>
```

No pegar estas variables en contribuciones, issues, capturas ni diapositivas. `AUTH_DEMO_ENABLED` es solo para la demostración; los datos cargados por el perfil demo son sintéticos y no representan contenido normativo.

## Frontend

Publicar `frontend` como Static Site en Render Free. El build es `npm ci && npm run build` y el directorio publicado es `frontend/dist`. Añadir la regla SPA `/* → /index.html` y una reescritura `/api/*` hacia la URL HTTPS del backend. Configurar el origen exacto del sitio en `CORS_ALLOWED_ORIGINS` y mantener HTTPS.

## Comprobación

Comprobar `/actuator/health`, el login de las cuentas demo, la biblioteca, el checklist, creación de una evidencia y su descarga después de reiniciar el servicio. Registrar URL, SHA, región, fecha, ejecutor y resultado. La cuenta docente debe ser una cuenta de prueba sin secretos reales.

El plan gratuito puede suspender servicios inactivos y tiene límites de uso. La entrega académica debe conservar también una copia local de respaldo.
