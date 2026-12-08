# #10 — Verificación central real

Fecha: 2026-12-08. Implementación en rama dependiente de PR #47, no entrega integrada en develop.

## Resultado comprobado

- Backend: 46 pruebas, 0 fallos, 0 errores y 0 omitidas; incluye migraciones y conservación del historial sobre PostgreSQL16 con Testcontainers.
- Frontend: 63 pruebas aprobadas; build aprobado y lint con salida0. Se conserva una advertencia informativa de React set-state-in-effect, no un error.
- Jar ejecutado con PostgreSQL16 real y migraciones V1/V2/V3.
- HTTP real: login/me/refresh/logout; creación/consulta/búsqueda/paginación/actualización/baja lógica de organizaciones; validación400, anónimo401, permisos403, inexistente404 y versión obsoleta409.
- Chrome real con Playwright, build de producción servido por Nginx: evaluador crea y edita; recarga conserva los datos; consultor solo lee, sin botones de escritura; administrador desactiva y consulta inactivas.
- La organización conserva nombre, actividad, createdAt y versión después de detener y volver a iniciar el backend JVM contra la misma base.
- La batería de navegador de autenticación también vuelve a pasar con este build.
- Se comprobó contra el jar real que una contraseña inválida no aparece reflejada en el JSON400.

## Regresión corregida por coordinación

Se detectó que PUT devolvía200 y modificaba una organización inactiva para un evaluador aunque GET la ocultaba. La regresión evaluadorNoPuedeModificarNiLeerUnaOrganizacionInactivaPorPut falló en RED (404 esperado frente a200). Ahora el servicio recibe el principal y comprueba actividad/rol antes de modificar: responde404, no revela la organización y conserva el nombre almacenado. Se comprobó tanto con MockMvc como con HTTP real desde el contexto del navegador.

## Revisión

La revisión independiente de OpenCode gratuito concluyó sin defectos bloqueantes de seguridad o lógica. Su resultado está en REVISION-FINAL-S2.json. Las sugerencias de documentación y UX se conservan como no bloqueantes, no se presentan como resueltas. Esto no sustituye la revisión de otro integrante del equipo.

No se declaran implementadas biblioteca, evaluación ni otras tareas ajenas. El flujo de evaluación de #13 sigue pendiente. Publicar este PR no elimina las dependencias #46/#12 ni autoriza avisar a Sebastián como desbloqueado.

Los datos y las cuentas de prueba son sintéticos. Los secretos de ejecución se generaron localmente fuera del repositorio y no se incluyen en la evidencia. Se verificó jar+PostgreSQL+build/Nginx; no se afirma haber reconstruido el despliegue completo con Docker Compose.
