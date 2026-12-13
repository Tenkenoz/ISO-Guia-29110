# Aporte de Jonathan Jaguaco al informe técnico final

**Módulos:** M7 Administración (RF-15), RBAC, RNF-03/RNF-07, CI y
endurecimiento del despliegue.
**Rama:** `feature/jonathan-s3-integral` (Sprint 3, issue #23).
**Fecha de evidencia:** 12 de diciembre de 2026.

## 1. Requisitos a cargo

| Requisito | Entrega | Evidencia principal |
|---|---|---|
| RF-15 / M7 | CRUD de familias, normas, apartados, ítems y usuarios/roles; auditoría básica; manual de administrador | `AdminApiIntegrationTest`, `openapi-admin-implemented.yaml`, manual |
| RNF-03 | RBAC real en backend y rutas/UI; contraseñas BCrypt; sesión JWT existente | Pruebas 401/403, login de usuario creado, `SecurityConfig` |
| RNF-07 | Teclado, foco, etiquetas, contraste, estados y rutas responsive en administración | `AdminPage.test.tsx`, CSS y revisión de componentes |
| RNF-01 | Se conserva el flujo de marcar ítem en menos de tres clics | No se modificó `StandardPartPage`/`EvaluationsPage` en ese flujo |
| Calidad de despliegue | Lint, pruebas, build, contrato, dependencias, secretos y archivos | `.github/workflows/ci.yml`, `scripts/validar-contrato.py` |
| Endurecimiento | Contraseña generada de Spring, cookies/CORS, errores, SPA, no-root y cabeceras | `IsoGuiaApplication`, nginx no privilegiado, `deploy/README.md` |
| Configuración reproducible | Compose, usuario de prueba fuera de Git, verificación real | `deploy/`, `verificar-despliegue.sh` |

## 2. Arquitectura de administración y seguridad

La autenticación existente emite un JWT de acceso y mantiene un refresh token en
cookie `HttpOnly`, `SameSite=Strict`. El filtro JWT recarga el usuario en cada
petición, de modo que una baja o cambio de rol surte efecto inmediato.

La administración agrega un prefijo `/api/v1/admin/**` protegido en dos niveles:

1. `SecurityConfig` declara `hasRole("ADMINISTRADOR")` antes de las reglas
   públicas del catálogo.
2. Cada controlador administrativo usa `@PreAuthorize("hasRole('ADMINISTRADOR')")`.

La interfaz oculta la ruta a evaluadores y consultores, pero la decisión final es
del servidor. Las pruebas demuestran 401 sin token y 403 con rol insuficiente.

### 2.1 Modelo de contenido

La migración V9 agrega `familia.orden`, `norma.orden` y `apartado.descripcion`, y
crea `administracion_auditoria`. Las bajas de normas, apartados e ítems son
lógicas para preservar evaluaciones, respuestas y evidencias. Una familia solo se
elimina si no tiene normas.

### 2.2 Usuarios y contraseñas

- El correo se normaliza a minúsculas.
- La contraseña se cifra con el `PasswordEncoder` BCrypt ya configurado.
- Se exige mínimo 12 caracteres y máximo 72 bytes UTF-8 (límite de BCrypt).
- La API nunca devuelve el hash ni refleja el valor rechazado en errores.
- Se impide la auto-baja y la degradación del último administrador activo.

### 2.3 Frontend

`AdminPage` organiza cinco paneles. Cada panel consume la API real; no usa mocks
en producción. Los formularios validan antes de enviar, pero muestran también el
error RFC 7807 del servidor. Los cambios se confirman solo después de la
respuesta real.

Para accesibilidad se añadió un enlace de salto, foco al contenido en cada
navegación SPA, título de documento por ruta, pestañas con navegación por
teclado, etiquetas y descripciones de error, tablas con `caption`/`scope` y
estados de carga, vacío y error.

## 3. Pipeline y controles verificables

El pipeline de GitHub Actions ejecuta:

- Backend: `./mvnw -B verify`, con pruebas H2 y PostgreSQL/Testcontainers.
- Frontend: `npm ci`, `npm run lint`, `npm test`, `npm run build`.
- Contrato: `python3 scripts/validar-contrato.py` sobre los tres documentos.
- Seguridad: Gitleaks sobre contenido e historia, Trivy para vulnerabilidades,
  secretos y misconfiguraciones; `npm audit` revisa el lockfile del frontend.
  La revisión de cambios de dependencias de GitHub queda documentada como
  mejora, pero no se ejecuta porque el gráfico de dependencias del repo no está
  habilitado y la cuenta no tiene administración para activarlo.
- Archivos: rechazo de `.env`, claves y certificados versionados.

El antiguo control de secretos solo miraba nombres de archivo. La nueva
configuración incorpora escaneo de contenido e historia. **No se declara “cero
vulnerabilidades”**: el resultado real debe consultarse en la ejecución del PR.

## 4. Resultados propios

| Nivel | Comando | Resultado |
|---|---|---|
| Backend | `./mvnw -B test` | 113 pruebas, 0 fallos/errores/omisiones |
| Administración | `./mvnw -Dtest=AdminApiIntegrationTest test` | 4 pruebas, 0 fallos |
| Frontend | `npm test` | 132 pruebas en 13 archivos |
| Lint | `npm run lint` | salida 0 con 19 advertencias, sin errores |
| Build | `npm run build` | correcto |
| Contrato | `python3 scripts/validar-contrato.py` | 3 documentos válidos |
| HTTP real | flujo automatizado con PostgreSQL 16 | 19/19 comprobaciones |
| Navegador | Chromium 136, escritorio/móvil | 11/11 comprobaciones |
| CRUD por UI | Chromium + backend + PostgreSQL reales | 4/4 (familia, usuario, norma y persistencia) |
| Trivy local | `aquasec/trivy:0.59.1` | Un HIGH de configuración (Dockerfile sin `USER`), corregido; reejecución sin HIGH/CRITICAL |
| Gitleaks local | `zricethezav/gitleaks:v8.24.0` | Solo `deploy/.env` local ignorado; fixtures sintéticos en allowlist |
| npm audit | lockfile del frontend | 0 vulnerabilidades informadas |

La evidencia HTTP real crea familia, norma, apartado, ítem y usuario; comprueba
que el catálogo público ve el contenido, que el usuario creado inicia sesión, que
el evaluador recibe 403, que el anónimo recibe 401, que el código duplicado
responde 409, que la auto-baja responde 400, que la auditoría registra los
cambios y que la norma desactivada responde 404 en el catálogo.

Archivo: `docs/testing/evidence/s3-jonathan/evidencia-http.json`.

## 5. Limitaciones

- La verificación de contraste es automatizada sobre elementos representativos y
  el recorrido de teclado se comprobó con Chromium; no es una auditoría manual
  completa con lector de pantalla real.
- La auditoría de dependencias completa se ejecuta en CI. Trivy local no resolvió
  todas las versiones hijas del POM; no se declara “cero vulnerabilidades”.
- El contenido de la evidencia es sintético; no acredita conformidad ISO ni
  reemplaza el inventario normativo de las 14 partes.
- El despliegue Compose no se reconstruyó completo en esta sesión; el script de
  verificación está listo para ejecutarse en el entorno de entrega.
- La revisión de pares, el merge y la aceptación académica siguen pendientes y
  no se simulan.

## 6. Declaración de uso de IA

Se utilizó un agente de desarrollo (OpenCode con un modelo de lenguaje) como
apoyo para redactar código, pruebas y documentación, y para ejecutar comandos de
verificación. Las decisiones de alcance, la revisión de riesgos, la aceptación y
la firma del equipo son responsabilidad de las personas. Los resultados
reportados provienen de ejecuciones reales en este checkout; no se inventaron
métricas, capturas, firmas ni aprobaciones. Las revisiones asistidas por IA no
sustituyen la revisión de pares exigida por la guía.

## 7. Guion de exposición (5–10 minutos)

1. Abrir `/administracion` como administrador y presentar las pestañas.
2. Crear una familia y una norma; mostrar el catálogo público actualizado.
3. Crear un apartado y un ítem; mostrar el checklist público.
4. Entrar como evaluador e intentar la ruta administrativa: UI redirige, API 403.
5. Mostrar auditoría y el rechazo de auto-baja.
6. Cerrar con el pipeline, la evidencia HTTP y las limitaciones.
