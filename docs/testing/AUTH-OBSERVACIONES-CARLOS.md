# Seguimiento de las observaciones de Carlos — PR #47 / issue #49

## Alcance y trazabilidad

Carlos aprobó PR #47 con cuatro observaciones no bloqueantes. Se integró exactamente el head aprobado `226e0747aac422d6424fae07a10996ff3d80a81d` mediante merge `0c62a8b2be22059ddd21e95233b9c791157a0287`. Estas correcciones se preparan después, en `fix/erick-auth-review-notes`, para conservar la trazabilidad de esa aprobación. No se autoaprueban cambios nuevos ni se agregan dependencias a organizaciones/biblioteca/evaluaciones.

## Correcciones

1. `frontend/README.md`: logout puede renovar una vez en su flujo dedicado; login/refresh no realizan renovación recursiva. No cambia el cliente.
2. `ApiExceptionHandler`: solo `InvalidRefreshTokenException` devuelve una cookie de eliminación mediante `RefreshCookieService.limpiar()`, conservando HTTP 401 y `application/problem+json`. Login incorrecto no elimina ni revoca una sesión de refresh válida. Se preserva la supresión de valores rechazados en errores.
3. `SecurityConfig`: se elimina el matcher de prueba. La cadena de `/api/v1/test/**` vive en una `@TestConfiguration` importada únicamente por `AuthFlowIntegrationTest`. Un contexto sin esa importación autentica correctamente `/auth/me` pero deniega el namespace de prueba incluso para EVALUADOR. El JAR no contiene fixtures, configuraciones ni referencias al namespace de prueba.
4. `deploy/.env.example`: cambiar FRONTEND_PORT exige ajustar CORS_ALLOWED_ORIGINS al esquema/host/puerto real; localhost y 127.0.0.1 son orígenes distintos. El listado también alimenta la validación de Origin de autenticación.

Se aclara además la regla de coordinación: el bloqueo se evalúa según dependencias integradas, no se perpetúa una instantánea de estados antiguos.

## Evidencia RED / GREEN

- El trabajador añadió primero las regresiones de cookie: Maven ejecutó 18 pruebas de `AuthFlowIntegrationTest`, con 3 fallos de aserción por ausencia de Set-Cookie y 0 errores. No se confunde el estado de un pipeline de shell con el resultado de Maven.
- Verificación independiente RED: en un worktree descartable sobre el merge de develop `0c62a8b`, se ejecutó `ProductionSecurityIsolationTest` sin las correcciones. Resultado real: 2 pruebas, 2 fallos, 0 errores, 0 omitidas y salida 1. Falló la ausencia de cookie de eliminación y el namespace devolvió 200 en vez de 403; `/auth/me` sí devolvió 200.
- Durante verificación central se corrigió una llamada a `ResponseEntity.mutate()` que no existe en la versión instalada. Se utiliza su builder compatible y se volvió a ejecutar toda la suite.
- GREEN central: `./mvnw -B -Dmaven.repo.local=<cache-local> -DargLine=-Xmx384m verify`, con JDK 21 y MAVEN_OPTS=-Xmx384m: 35 pruebas, 0 fallos, 0 errores, 0 omitidas; empaquetado aprobado. Conteos contrastados con los XML de Surefire, incluidas 7 pruebas de migraciones con PostgreSQL/Testcontainers.
- Frontend: `npm ci --silent && npm test && npm run lint && npm run build`: 52 pruebas aprobadas, lint y build correctos.
- Se comprobaron cookies HttpOnly/SameSite=Strict/Path=/api/v1/auth/Max-Age=0, tanto con Secure=false como con Secure=true. La sesión válida continúa pudiendo refrescarse después de un login incorrecto.
- Se inspeccionó el JAR repaquetado: ningún RoleTestEndpoint, TestSecurityConfig ni ProductionSecurityIsolationTest; ninguna clase de producción contiene `/api/v1/test/`.

## Límites

El trabajador gratuito de OpenCode aportó tests/cambios y después agotó su cuota. El coordinador completó y verificó los cambios sin activar trabajadores de pago. No se cambian esquema ni organizaciones. Las pruebas HTTP sobre JVM/PostgreSQL y navegador de la entrega original siguen documentadas por separado; no se presentan como repetidas por este seguimiento. La revisión del nuevo PR por otro integrante sigue siendo necesaria antes de integrarlo.
