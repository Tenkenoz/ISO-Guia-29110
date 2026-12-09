# #46 — Regresión de actualización de usuario

Durante la revisión central se detectó que la rotación limpia el contexto JPA y
luego hacía merge de un snapshot de Usuario para guardar su último acceso. Ese
merge podía sobrescribir una baja o cambio de rol concurrente. El mismo patrón se
eliminó del login.

Se añadió RefreshUserRaceTest: en RED esperaba el rechazo tras una baja concurrente
y falló porque no se lanzaba InvalidRefreshTokenException. En GREEN se utiliza una
actualización JPQL condicional de último acceso únicamente, sin guardar el snapshot
completo y rechazando la operación si el usuario ya no está activo. La suite central
completa posterior: 30 pruebas, 0 fallos, 0 errores, 0 omitidas.

La prueba aislada usa un interleaving determinista con Mockito; el flujo normal se
vuelve a comprobar con HTTP/H2 y las migraciones reales con PostgreSQL Testcontainers.
No se presenta la simulación de concurrencia como un ensayo de carga en producción.
