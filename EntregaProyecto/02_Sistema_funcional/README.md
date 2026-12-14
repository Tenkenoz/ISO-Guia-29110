# 2. Sistema funcional

## Accesos publicados

- Frontend: https://iso-guia-29110-web.onrender.com
- Backend: https://iso-guia-29110-api.onrender.com
- Salud del backend: https://iso-guia-29110-api.onrender.com/actuator/health

La ampliación de checklists debe comprobarse en la instancia desplegada después de integrar y redesplegar el PR correspondiente. No se incluyen credenciales en Git; el usuario de prueba se entrega por un canal privado o se crea temporalmente para la demostración.

## Alternativa reproducible local

`docker-compose.yml`, `nginx.conf` y `.env.example` permiten levantar el sistema sin publicar secretos. La guía completa está en `Guia_despliegue_gratuito.md`.

## Advertencia de seguridad

No añadir aquí contraseñas, tokens JWT, claves de Supabase ni valores reales de variables protegidas.
