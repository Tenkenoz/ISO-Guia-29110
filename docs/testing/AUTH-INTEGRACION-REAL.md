# #46 — Verificación central de integración real

Fecha: 2026-12-08. Rama de implementación; esto no certifica merge en develop.

- Backend Spring Boot ejecutado como jar con JDK21, PostgreSQL16 real y migraciones Flyway.
- Suite backend central: 30 pruebas, 0 fallos, 0 errores, 0 omitidas. Incluye PostgreSQL Testcontainers.
- Frontend: 52 pruebas aprobadas; lint y build aprobados.
- HTTP real: anónimo401, JSON/login inválido400, credenciales incorrectas401, login200, /me200, refresh200 rotativo, replay del anterior401, logout204, refresh revocado401.
- Navegador Chrome real (Playwright) sobre build de producción servido por Nginx: login contra API, cookie HttpOnly/SameSite=Strict, ausencia de tokens en storage, recarga con refresh/me, acceso directo SPA a /biblioteca, logout remoto, recarga sin restaurar sesión cerrada, mensaje de credenciales incorrectas y ninguna excepción JavaScript.
- La ruta /biblioteca solo se comprobó como fallback SPA y navegación de la base existente: NO se afirma que #12 esté implementada.
- Configuración Nginx del repositorio: nginx -t aprobado; Compose: config --quiet aprobado.

Corrección de coordinación detectada durante revisión: una guarda de generación en memoria no evita Set-Cookie de un refresh tardío. Se añadió prueba que FALLÓ antes del cambio (se envió login mientras refresh estaba pendiente); ahora login espera el refresh previo y las 52 pruebas pasan. Los workers también añadieron regresiones de logout con access token expirado y respuestas401 simultáneas/escalonadas.

Los secretos de verificación son aleatorios y viven fuera del repositorio, sin registrarse en la evidencia. Las cuentas son explícitamente sintéticas, no credenciales reales. La prueba fue local sobre jar + PostgreSQL + build/Nginx; no se declara un build completo Docker Compose si no se ejecutó.

Antes de comunicar #10/#12/#13 como listas, esperar revisión por otro integrante y merge de las dependencias en develop. Esta revisión técnica asistida no sustituye dicha aprobación.
