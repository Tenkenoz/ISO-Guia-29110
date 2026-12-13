# MT-01 Manual técnico — ISO-Guía 29110

> Estado vigente de integración, 13/12/2026: main `b00a7b6` ya publica V11 y la persistencia de evidencias en PostgreSQL. La ampliación `9441b38` se revisa en PR #72: 78 ítems académicos en 14 partes, trece del ejemplo de Tabla 7 y cinco por otra parte; fixtures previos conservados inactivos. Verificación: 125 pruebas backend, 140 frontend y 36 comprobaciones PostgreSQL/HTTP/Chromium; 220 muestras locales de rendimiento. No se transforma el diagnóstico local en laboratorio, ni este manual en una instalación externa. Los registros antiguos se conservan como históricos.

| Campo | Detalle |
|---|---|
| Código | MT-01 |
| Producto | Manual técnico: instalación, despliegue y mantenimiento |
| Proyecto | ISO-Guía 29110 (Grupo 1) |
| Autor | Carlos Caiza |
| Revisores | Sebastián Lasso (primera versión, PR #52); Erick Obando (actualización del Sprint 3) |
| Sprint | 3 — Integración funcional y entrega |
| Rama | `fix/erick-s3-integracion-final` (conserva autoría documental de Carlos) |
| Issue | [#15 — [S3 · 2/4] Carlos: fichas, enlaces, historial y manual técnico](https://github.com/Tenkenoz/ISO-Guia-29110/issues/15), que absorbió a #27 |
| Versión verificada (histórica) | `develop` en `9e9a012` para la ejecución de §15.1 |
| Ampliación en revisión | `9441b38`, PR #72; base publicada main `b00a7b6` con V11 |
| Fecha | 13 de diciembre de 2026 (actualización de alcance) |
| Estado | Candidata pendiente de integración y aceptación final; falta la instalación en un equipo distinto (§15.2) |

> **Alcance de esta versión.** Base publicada main `b00a7b6` con V1–V11. Este manual documenta además la ampliación de checklists de `9441b38`, PR #72 en revisión: 78 ítems académicos con procedencia explícita. IP-01 registra 36 comprobaciones reales y §15.1 conserva una instalación histórica distinta. No se afirman integración de #72, validación normativa completa, aceptación docente ni instalación externa que todavía no consten.

## Contenido

1. [Objetivo y alcance](#1-objetivo-y-alcance)
2. [Arquitectura de despliegue](#2-arquitectura-de-despliegue)
3. [Requisitos](#3-requisitos)
4. [Obtención del código y convenciones](#4-obtención-del-código-y-convenciones)
5. [Variables de configuración](#5-variables-de-configuración)
6. [Instalación con Docker Compose](#6-instalación-con-docker-compose)
7. [Verificación posterior a la instalación](#7-verificación-posterior-a-la-instalación)
8. [Base de datos, migraciones y semillas](#8-base-de-datos-migraciones-y-semillas)
9. [Usuarios iniciales](#9-usuarios-iniciales)
10. [Ejecución nativa para desarrollo y pruebas](#10-ejecución-nativa-para-desarrollo-y-pruebas)
11. [Despliegue en servidor](#11-despliegue-en-servidor)
12. [Respaldo y restauración](#12-respaldo-y-restauración)
13. [Actualización y mantenimiento](#13-actualización-y-mantenimiento)
14. [Solución de errores](#14-solución-de-errores)
15. [Registro de verificación](#15-registro-de-verificación)
16. [Trazabilidad](#16-trazabilidad)
17. [Pendientes](#17-pendientes)
18. [Referencias](#18-referencias)

---

## 1. Objetivo y alcance

Permitir que una persona distinta del equipo de desarrollo instale, configure, opere,
respalde y actualice ISO-Guía 29110 sin pasos implícitos (RNF-06, CA-12).

Incluye: requisitos, variables, instalación con Docker Compose (vía recomendada),
ejecución nativa para desarrollo, base de datos y semillas, usuarios iniciales,
despliegue en servidor con HTTPS, respaldo y restauración, actualización, tareas de
mantenimiento y solución de errores.

No incluye el uso funcional de la aplicación (manual de usuario, #28) ni el diseño
interno del código (ARQ-01, DIS-01).

## 2. Arquitectura de despliegue

```text
Navegador ──HTTP(S)──► frontend  (nginx-unprivileged 1.27 + build de React)  puerto FRONTEND_PORT → 8080 (uid 101)
                          │  /api/*  proxy al mismo origen
                          ▼
                       backend   (Spring Boot 4.2, JRE 21, uid 10001)  puerto BACKEND_PORT → 8080
                          │  JDBC                    │ archivos
                          ▼                          ▼
                       db (PostgreSQL 16)         volumen evidence_data
                       volumen db_data            /var/lib/isoguia/evidence
                       5432 solo en la red interna
```

| Servicio | Imagen / construcción | Persistencia | Salud | Notas |
|---|---|---|---|---|
| `db` | `postgres:16-alpine` | volumen `db_data` | `pg_isready` | El puerto 5432 **no** se publica en el host. |
| `backend` | `backend/Dockerfile`: compila con JDK 21 y ejecuta con JRE 21 como usuario sin privilegios | volumen `evidence_data` | `GET /actuator/health` = `UP` | Aplica las migraciones Flyway al arrancar. |
| `frontend` | `frontend/Dockerfile`: compila con Node 22 y sirve con `nginxinc/nginx-unprivileged:1.27-alpine`; ejecuta como uid 101 | — | `GET /healthz` = `ok` | Escucha en 8080 dentro del contenedor. Usa `deploy/nginx.conf`: proxy `/api/`, recarga de rutas SPA y `client_max_body_size 12m`. |

Orden de arranque garantizado por Compose: `db` saludable → `backend` saludable →
`frontend`. Los tres servicios usan `restart: unless-stopped`.

El navegador solo habla con el frontend: Nginx reenvía `/api/v1` al backend en el mismo
origen, por eso la cookie HttpOnly de refresh funciona sin depender de CORS.

La SPA expone las rutas `/`, `/organizaciones`, `/biblioteca`, `/biblioteca/:codigo`,
`/evaluaciones`, `/tablero`, `/historial` y `/administracion`; esta última solo para el rol
`ADMINISTRADOR`. La API se sirve bajo `/api/v1` y agrupa autenticación (`/auth`), catálogo
(`/families`, `/standards`, `/catalog`), organizaciones (`/organizations`), evaluaciones
(`/assessments`, incluidas métricas, brechas, reportes, historial, comparación, evidencias
y acciones de mejora), descarga de evidencias (`/evidences`) y administración (`/admin`,
solo `ADMINISTRADOR`).

Los reportes PDF y XLSX se generan dentro del backend con PDFBox y Apache POI, con las
fuentes estándar de PDF: no requieren paquetes ni fuentes instalados en el sistema ni en
la imagen (verificado en §15.1).

## 3. Requisitos

### 3.1 Instalación con Docker (recomendada)

| Componente | Requisito | Verificado en §15 |
|---|---|---|
| Git | 2.x | Sí |
| Docker Engine (Linux) o Docker Desktop (Windows/macOS) | Compose v2: comando `docker compose`, no `docker-compose` | Docker 29.10.1, Compose 5.8.1 |
| Generador de secretos | `openssl` (Linux/macOS; en Windows lo incluye Git Bash) | Sí |
| Navegador | Chrome, Firefox o Edge actuales | Sí |
| Internet en la primera construcción | Docker Hub, Maven Central y registro npm | Sí |

No se necesita JDK, Node ni PostgreSQL en el equipo: se compilan dentro de las imágenes.
En Windows usar Docker Desktop con WSL 2. Si la cuenta Linux no pertenece al grupo
`docker`, agregarla (`sudo usermod -aG docker $USER` y volver a iniciar sesión) en lugar
de ejecutar Compose con `sudo`.

**Recursos medidos** (§15.1): imágenes de 616 MB (backend), 76 MB (frontend) y 421 MB
(PostgreSQL); en reposo el backend usa ≈ 390 MiB de RAM, la base ≈ 43 MiB y Nginx
≈ 7 MiB. Recomendación mínima: 2 núcleos, 4 GB de RAM libres y 5 GB de disco libres,
incluida la caché de construcción.

### 3.2 Ejecución nativa (solo desarrollo)

| Componente | Requisito |
|---|---|
| JDK | 21 o superior con `javac` (CI usa Temurin 21; el `pom.xml` compila para Java 21). |
| Node.js | 22.22.2 o superior dentro de la rama 22 (CI), 24.15+ o 26+. |
| PostgreSQL | 16, local o en contenedor. |
| Docker | Necesario para las pruebas con Testcontainers del backend. |

### 3.3 Puertos

| Puerto del host | Servicio | Variable | Uso |
|---|---|---|---|
| 5173 | frontend | `FRONTEND_PORT` | Acceso de los usuarios; el contenedor escucha en 8080 (`FRONTEND_PORT` → 8080). |
| 8080 | backend | `BACKEND_PORT` | Diagnóstico y `actuator/health`; en servidor, solo `127.0.0.1` (§11). |
| — | db | — | No publicado; acceso con `psql` dentro del contenedor (§8.3). |

## 4. Obtención del código y convenciones

```bash
git clone https://github.com/Tenkenoz/ISO-Guia-29110.git
cd ISO-Guia-29110
git switch main      # versión entregable; develop solo para integración del equipo
```

Todos los comandos de este manual se ejecutan **desde la raíz del repositorio**.

Para no repetir los parámetros de Compose, definir esta función en la terminal:

```bash
# bash / zsh (Linux, macOS, Git Bash)
isoguia() { docker compose -p isoguia --env-file deploy/.env -f deploy/docker-compose.yml "$@"; }
```

```powershell
# PowerShell
function isoguia { docker compose -p isoguia --env-file deploy/.env -f deploy/docker-compose.yml @args }
```

`-p isoguia` fija el nombre del proyecto de Compose. Sin él, Compose usa el nombre de
la carpeta del archivo (`deploy`), un nombre genérico que puede coincidir con otros
proyectos del equipo. Los volúmenes quedan como `isoguia_db_data` e
`isoguia_evidence_data`. Si se instaló antes con el comando sin `-p`, los datos están en
`deploy_db_data`; para conservarlos, migrarlos con respaldo y restauración (§12).

## 5. Variables de configuración

Las variables se definen en `deploy/.env`, copia local de `deploy/.env.example`. El
archivo `.env` está en `.gitignore` y la CI rechaza su presencia en el repositorio.

| Variable | Servicio | Obligatoria | Valor por defecto | Regla |
|---|---|---|---|---|
| `POSTGRES_DB` | db | No | `isoguia` | Nombre de la base. Solo se aplica al crear el volumen por primera vez. |
| `POSTGRES_USER` | db | No | `isoguia` | Usuario propietario. Solo se aplica al crear el volumen. |
| `POSTGRES_PASSWORD` | db | **Sí** | — | Contraseña del usuario. Solo se aplica al crear el volumen; para cambiarla después ver §13.2. |
| `DB_URL` | backend | No | `jdbc:postgresql://db:5432/isoguia` | `db` es el nombre del servicio en la red de Compose; la base debe coincidir con `POSTGRES_DB`. |
| `DB_USERNAME` | backend | No | `isoguia` | Igual a `POSTGRES_USER`. |
| `DB_PASSWORD` | backend | **Sí** | — | Igual a `POSTGRES_PASSWORD`. |
| `CORS_ALLOWED_ORIGINS` | backend | No | `http://localhost:5173` | Orígenes exactos separados por coma: esquema, host y puerto, sin ruta, barra final ni comodín. Toda petición con `Origin` fuera de la lista recibe 403. `localhost` y `127.0.0.1` son orígenes distintos. |
| `EVIDENCE_STORAGE_PATH` | backend | No | `/var/lib/isoguia/evidence` | Ruta dentro del contenedor, montada en `evidence_data`. No cambiarla sin cambiar el montaje. |
| `AUTH_JWT_SECRET` | backend | **Sí** | — | Mínimo 32 bytes. Generar con `openssl rand -hex 32`. Cambiarlo invalida los access tokens vigentes (§13.2). |
| `AUTH_JWT_ISSUER` | backend | No | `iso-guia` | Emisor de los JWT. |
| `AUTH_ACCESS_TOKEN_TTL` | backend | No | `PT30M` | Duración ISO-8601 del access token. |
| `AUTH_REFRESH_TOKEN_TTL` | backend | No | `P30D` | Duración ISO-8601 del refresh token. |
| `AUTH_REFRESH_COOKIE_SECURE` | backend | No | `true` en Compose; `false` en la plantilla | `false` solo para HTTP local. En HTTPS, `true`. |
| `AUTH_DEMO_ENABLED` | backend | No | `false` | Crea las cuentas de demostración (§9.1). Desactivar en producción. |
| `AUTH_DEMO_PASSWORD` | backend | Si la demo está activa | — | Mínimo 12 caracteres. |
| `SPRING_PROFILES_ACTIVE` | backend | No | vacío | `demo` carga el checklist sintético **no normativo** (§8.2). Una base que arrancó con `demo` debe seguir con `demo` (§14). Vacío en producción. |
| `BACKEND_PORT` | Compose | No | `8080` | Puerto del host. Acepta `IP:puerto`, por ejemplo `127.0.0.1:8080`. |
| `FRONTEND_PORT` | Compose | No | `5173` | Igual que el anterior. Si cambia, actualizar `CORS_ALLOWED_ORIGINS`. |
| `SERVER_PORT` | backend nativo | No | `8080` | Solo ejecución nativa (§10). |
| `VITE_API_BASE_URL` | frontend (build) | No | `/api/v1` | Se incorpora al build y es pública. En Compose se usa el valor por defecto. |

Reglas para los valores:

- Generar contraseñas y secretos con `openssl rand -hex 24` / `openssl rand -hex 32`.
  Los valores hexadecimales evitan problemas con `$`, comillas, espacios o `#`, que
  Compose interpreta dentro de `.env`.
- No reutilizar los valores de otro integrante ni copiarlos en issues, PR o capturas.
- `deploy/.env` contiene secretos: guardarlo con permisos restringidos
  (`chmod 600 deploy/.env` en Linux) y respaldarlo fuera del repositorio.

## 6. Instalación con Docker Compose

1. **Crear la configuración local.**

   ```bash
   cp deploy/.env.example deploy/.env          # PowerShell: Copy-Item deploy/.env.example deploy/.env
   openssl rand -hex 24                        # contraseña de la base
   openssl rand -hex 32                        # secreto JWT
   ```

2. **Editar `deploy/.env`.** Pegar la contraseña en `POSTGRES_PASSWORD` **y** en
   `DB_PASSWORD` (el mismo valor), y el secreto en `AUTH_JWT_SECRET`. Para una
   instalación local por HTTP, conservar `AUTH_REFRESH_COOKIE_SECURE=false`. Para
   disponer de cuentas de prueba, poner `AUTH_DEMO_ENABLED=true` y una contraseña de 12
   caracteres o más en `AUTH_DEMO_PASSWORD` (§9.1). Para probar evaluaciones, métricas,
   reportes e historial, poner también `SPRING_PROFILES_ACTIVE=demo` (§8.2): sin él no
   hay ítems que evaluar.

3. **Validar la configuración.** Sin salida significa correcto; si falta una variable
   obligatoria, Compose indica cuál.

   ```bash
   isoguia config --quiet
   ```

4. **Construir e iniciar.** `--wait` espera hasta que los tres servicios estén saludables.
   La primera construcción tarda ≈ 2 a 3 minutos más la descarga de las imágenes base
   (§15.1); las siguientes usan la caché.

   ```bash
   isoguia up -d --build --wait
   ```

5. **Comprobar el estado.** `db`, `backend` y `frontend` deben mostrar `(healthy)`.

   ```bash
   isoguia ps
   ```

6. **Abrir** <http://localhost:5173> y continuar con la verificación (§7).

Operación diaria:

| Acción | Comando | Efecto sobre los datos |
|---|---|---|
| Ver registros | `isoguia logs -f backend` | Ninguno |
| Detener | `isoguia stop` | Se conservan |
| Iniciar de nuevo | `isoguia up -d --wait` | Se conservan |
| Eliminar contenedores | `isoguia down` | Se conservan los volúmenes |
| **Eliminar todo** | `isoguia down -v` | **Borra la base y las evidencias.** Solo en desarrollo o tras respaldar. |

## 7. Verificación posterior a la instalación

Las comprobaciones V-01 a V-11 forman la lista de aceptación. §15.1 conserva la ejecución histórica de `9e9a012`. La regresión actual de `9441b38` se registra en IP-01, con PostgreSQL real y 36 comprobaciones HTTP/navegador; no sustituye una instalación externa ni afirma ejecutar todos los procedimientos de respaldo/restauración.

| # | Comprobación | Cómo | Resultado esperado |
|---|---|---|---|
| V-01 | Contenedores | `isoguia ps` | `db`, `backend` y `frontend` `(healthy)` |
| V-02 | Salud del backend | `curl http://localhost:8080/actuator/health` | `{"groups":["liveness","readiness"],"status":"UP"}` |
| V-03 | Frontend | Abrir <http://localhost:5173> | Pantalla de inicio de sesión |
| V-04 | Recarga de ruta SPA | Abrir <http://localhost:5173/historial> y <http://localhost:5173/administracion> y recargar | La aplicación carga; Nginx no devuelve 404 (la ruta administrativa exige rol `ADMINISTRADOR`) |
| V-05 | Migraciones | Consulta 1 | Base y ampliación: V1–V11. Con la ampliación hay cinco repetibles (seis con perfil demo), todas con success = t; el dataset nuevo es R__04 |
| V-06 | Catálogo inicial | Consulta 2 | 1 familia, 14 normas, 19 relaciones y 78 ítems académicos activos de R__04; fixtures demo conservados inactivos |
| V-07 | Inicio de sesión | Ingresar con una cuenta (§9) | Se muestra el panel; recargar la página conserva la sesión |
| V-08 | Persistencia | Crear una organización, `isoguia down`, `isoguia up -d --wait` | La organización sigue registrada |
| V-09 | Biblioteca y fichas | Abrir **Biblioteca** y la ficha de 29110-5-1-2 | 14 normas; la ficha muestra el enlace al sitio oficial y las normas relacionadas |
| V-10 | Evaluación académica | Como evaluador, crear una organización y, en **Listas de verificación**, una evaluación de 29110-5-1-2; responder los 13 ítems académicos y finalizarla | Queda finalizada y en solo lectura; aparece en **Historial** y en **Tablero y reportes** |
| V-11 | Reportes | En **Tablero y reportes**, como administrador o evaluador, «Descargar PDF» y «Descargar XLSX» | Ambos archivos se descargan y se abren |

```bash
# Consulta 1
isoguia exec db psql -U isoguia -d isoguia -c \
  "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;"
# Consulta 2
isoguia exec db psql -U isoguia -d isoguia -c \
  "SELECT (SELECT count(*) FROM familia) AS familias, (SELECT count(*) FROM norma) AS normas,
          (SELECT count(*) FROM relacion_norma) AS relaciones, (SELECT count(*) FROM apartado) AS apartados,
          (SELECT count(*) FROM item_verificacion) AS items;"
```

Si se cambió `POSTGRES_USER` o `POSTGRES_DB`, reemplazar `isoguia` en `-U` y `-d`.

## 8. Base de datos, migraciones y semillas

### 8.1 Migraciones

Flyway aplica las migraciones de `backend/src/main/resources/db/migration` cada vez que
arranca el backend. Hibernate usa `ddl-auto=validate`: si una entidad no coincide con
el esquema, el backend no inicia.

| Archivo | Tipo | Contenido | Issue / integración |
|---|---|---|---|
| `V1__esquema_inicial.sql` | Versionada | Esquema del modelo REQ-01 / DIS-01 | #8 |
| `V2__autenticacion_refresh.sql` | Versionada | Refresh tokens y último acceso | #46 |
| `V3__organizaciones.sql` | Versionada | Ampliación de organización y bloqueo optimista | #10 |
| `V4__fichas_normas.sql` | Versionada | Datos de ficha de norma, cita de la fuente y relaciones del catálogo | #15 |
| `V5__reapertura_evaluacion.sql` | Versionada | Tabla `evaluacion_reapertura`: reaperturas auditadas con el resultado anterior | #15 |
| `V6__evidence_metadata.sql` | Versionada | Metadatos de evidencia: observación, responsable y fecha de actualización | #16; integrada en `develop` `3302e51` |
| `V7__structured_improvement_actions.sql` | Versionada | Tablas `accion_mejora` y `accion_mejora_historial` para acciones estructuradas | #16; integrada en `develop` `3302e51` |
| `V8__checklist_traceability.sql` | Versionada | Trazabilidad del ítem (proceso, actividad, tarea, evidencia y fuentes) y estado de validación | #16; integrada en `develop` `3302e51` |
| `V9__administracion_contenido_rbac.sql` | Versionada | Orden de familia y norma, descripción de apartado y tabla `administracion_auditoria` | #23; integrada en develop `d40aaf9` mediante #66 |
| `V10__membresia_congelada_evaluacion.sql` | Versionada | Miembros exactos del checklist de cada cierre; relleno histórico solo si todas las respuestas y sus conteos coinciden con el resultado congelado | #17; integrado mediante #68/#69 |
| `V11__evidencia_persistente_en_base.sql` | Versionada | Contenido BYTEA de archivos, persistencia database para hosting | PR #70/#71 integrado en main b00a7b6 |
| `R__04_checklists_normativos.sql` | Repetible | 78 ítems académicos en 14 partes; no autovalida fuentes ni reactiva bajas | PR #72 en revisión |
| `R__01_familia_iso29110.sql` | Repetible | Familia ISO/IEC 29110 | #11, #15 |
| `R__02_catalogo_iso29110.sql` | Repetible | Catálogo de 14 normas, fichas, fuentes y tipo de acceso | #11, #15 |
| `R__02z_mapa_relaciones.sql` | Repetible | Relaciones básicas del mapa del catálogo | #12 |
| `R__03_relaciones_iso29110.sql` | Repetible | 19 relaciones entre las partes de la familia | #15 |
| `db/demo/R__03_checklist_demo.sql` | Repetible, solo perfil `demo` | Apartado e ítems sintéticos **no normativos** de 29110-5-1-2 | #13 |

Reglas de mantenimiento:

- Una migración `V` integrada **nunca se edita**: Flyway detecta el cambio de checksum y
  el backend no arranca. Todo cambio de esquema se publica como `V<n+1>__descripcion.sql`.
- Las migraciones `R__` se reaplican cuando cambia su contenido. Usan
  `INSERT … ON CONFLICT … DO UPDATE`, por lo que reaplicarlas no duplica filas.
- No ejecutar DDL manual en ningún entorno: el esquema solo cambia mediante migraciones.
- V6–V9 son aditivas y no crean contenido normativo. V8 deja el contenido existente en
  `PENDIENTE_VALIDACION` y los fixtures `demo` en `DEMO_NO_NORMATIVO`; la validación
  humana del contenido sigue pendiente (#20).
- Main `b00a7b6` incluye V1–V11. V11 añade contenido BYTEA para evidencia en modo database. La ampliación de datos R__04 se revisa en #72; no es una nueva migración versionada ni está desplegada por existir este documento.

### Persistencia V11 para hosting gratuito

Configurar `EVIDENCE_STORAGE_MODE=database` almacena los bytes de nuevos archivos en `evidencia.contenido`; el modo local por defecto sigue siendo filesystem. Mantener las credenciales de BD fuera de Git. Antes de cambiar de modo en una base existente, respaldar archivos/BD y comprobar la descarga de los archivos previos: V11 no importa automáticamente archivos antiguos al BYTEA. El despliegue gratuito usa PostgreSQL/Supabase para sobrevivir al filesystem efímero del contenedor.

### 8.2 Semillas

| Semilla | Estado en la ampliación `9441b38` |
|---|---|
| Familia y catálogo de normas | Cargados automáticamente: 1 familia, 14 normas con su ficha y 19 relaciones. |
| Apartados e ítems de verificación | Ampliación PR #72: 78 ítems académicos para 14 partes (13 del ejemplo del Perfil Básico y cinco por otra parte). Se cargan sin perfil demo, con fuentes y revisión pendiente; no equivalen al texto íntegro ISO. Los fixtures previos se conservan inactivos. |
| Evidencias y acciones de mejora | Sin datos iniciales; se crean desde la aplicación con las tablas de V6 y V7. |
| Usuarios | Ninguno por migración; ver §9. |

El perfil `demo` deja huella en la base: Flyway registra su migración. Una base que
arrancó con `demo` no arranca sin él (§14), y quitarlo tampoco borra los ítems
sintéticos. Para dejar de usarlo, reiniciar la base en desarrollo (§8.3) o restaurar un
respaldo tomado antes de activarlo (§12.4). No activar `demo` en una base con datos
reales.

### 8.3 Acceso a la base

```bash
isoguia exec db psql -U isoguia -d isoguia     # consola interactiva; salir con \q
```

Para reiniciar **solo en desarrollo** con una base vacía: `isoguia down -v` y
`isoguia up -d --wait`. Las migraciones y semillas se vuelven a aplicar solas.

## 9. Usuarios iniciales

### 9.1 Cuentas de demostración (desarrollo y demostración)

Con `AUTH_DEMO_ENABLED=true` y `AUTH_DEMO_PASSWORD` de 12 caracteres o más, el backend
crea al arrancar, si no existen:

| Correo | Rol |
|---|---|
| `admin@demo.local` | ADMINISTRADOR |
| `evaluador@demo.local` | EVALUADOR |
| `consultor@demo.local` | CONSULTOR |

Las tres usan la contraseña de `AUTH_DEMO_PASSWORD`. El inicializador **no modifica
cuentas existentes**: cambiar `AUTH_DEMO_PASSWORD` después del primer arranque no cambia
su contraseña. Para regenerarlas en desarrollo, reiniciar la base (§8.3). En producción,
`AUTH_DEMO_ENABLED=false`.

### 9.2 Primer administrador sin modo demostración (servidor)

Develop `d40aaf9` ya integra la pantalla de administración de usuarios y contenido (#23, PR #66). En un servidor vacío sin cuentas demo, el primer administrador se crea con SQL; la UI requiere una cuenta administrativa existente. Esta instrucción de arranque inicial no depende de que el PR esté pendiente. `pgcrypto` genera un hash bcrypt compatible con el
`BCryptPasswordEncoder` del backend. La contraseña se lee sin eco y se pasa al
contenedor como variable de entorno, no como argumento de la línea de comandos.

```bash
read -rs -p "Contraseña del administrador (12+ caracteres): " ADMIN_PASSWORD; echo; export ADMIN_PASSWORD
isoguia exec -T -e ADMIN_PASSWORD db sh -c \
  'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -v clave="$ADMIN_PASSWORD"' <<'SQL'
CREATE EXTENSION IF NOT EXISTS pgcrypto;
INSERT INTO usuario (nombre, correo, contrasena_hash, rol, activo)
VALUES ('Administrador', lower('admin@su-dominio.example'), crypt(:'clave', gen_salt('bf', 12)), 'ADMINISTRADOR', TRUE);
DROP EXTENSION pgcrypto;
SQL
unset ADMIN_PASSWORD
```

Reemplazar el nombre y el correo antes de ejecutarlo. La salida esperada es
`CREATE EXTENSION`, `INSERT 0 1` y `DROP EXTENSION`; después se puede iniciar sesión con
ese correo. La extensión se elimina porque la aplicación no la usa. Mientras la
administración de la candidata no esté integrada, para desactivar una cuenta:

```bash
isoguia exec db psql -U isoguia -d isoguia -c \
  "UPDATE usuario SET activo = FALSE WHERE lower(correo) = lower('cuenta@su-dominio.example');"
```

Una cuenta inactiva recibe 401 al iniciar sesión o renovar su sesión.

## 10. Ejecución nativa para desarrollo y pruebas

1. **PostgreSQL 16.** Una instalación local o un contenedor aislado. Si el puerto 5432
   ya está ocupado, usar otro (por ejemplo `55432`) y ajustar `DB_URL`.

   ```bash
   docker run -d --name isoguia-pg -e POSTGRES_DB=isoguia -e POSTGRES_USER=isoguia \
     -e POSTGRES_PASSWORD=<contraseña-local> -p 127.0.0.1:5432:5432 postgres:16-alpine
   ```

2. **Backend** (Spring Boot no lee archivos `.env`; exportar las variables en la terminal):

   ```bash
   cd backend
   export DB_URL=jdbc:postgresql://localhost:5432/isoguia DB_USERNAME=isoguia DB_PASSWORD=<contraseña-local>
   export AUTH_JWT_SECRET=$(openssl rand -hex 32) AUTH_REFRESH_COOKIE_SECURE=false
   export CORS_ALLOWED_ORIGINS=http://localhost:5173
   export AUTH_DEMO_ENABLED=true AUTH_DEMO_PASSWORD=<12+ caracteres>   # opcional
   export SPRING_PROFILES_ACTIVE=demo                                  # opcional: checklist sintético (§8.2)
   ./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
   ```

3. **Frontend**, en otra terminal:

   ```bash
   cd frontend
   npm ci
   npm run dev                     # http://localhost:5173
   ```

   Vite reenvía `/api` a `http://localhost:8080`. Si el backend usa otro `SERVER_PORT`,
   el proxy no lo sigue: definir `VITE_API_BASE_URL` con la URL absoluta terminada en
   `/api/v1` y agregar el origen del frontend a `CORS_ALLOWED_ORIGINS`.

4. **Pruebas**, las mismas que ejecuta la CI (`.github/workflows/ci.yml`):

   ```bash
   (cd backend && ./mvnw test)                                   # requiere Docker para Testcontainers
   (cd frontend && npm run lint && npm test && npm run build)
   ```

## 11. Despliegue en servidor

Configuración de referencia para un servidor Linux con Docker Engine, el plugin de
Compose, un dominio y HTTPS. Se instala igual que en §6, con estos cambios en
`deploy/.env`:

| Variable | Local | Servidor |
|---|---|---|
| `AUTH_REFRESH_COOKIE_SECURE` | `false` | `true` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | `https://isoguia.su-dominio.example` (el origen exacto que verá el navegador) |
| `AUTH_DEMO_ENABLED` | `true` (opcional) | `false`; crear el administrador según §9.2 |
| `FRONTEND_PORT` | `5173` | `127.0.0.1:5173`: solo el proxy TLS puede alcanzarlo |
| `BACKEND_PORT` | `8080` | `127.0.0.1:8080`: el backend no queda expuesto a la red |

El enlace a `127.0.0.1` se verificó (§15). Delante del frontend se coloca un proxy con
TLS. Ejemplo con Caddy, que obtiene y renueva el certificado automáticamente:

```caddyfile
isoguia.su-dominio.example {
    reverse_proxy 127.0.0.1:5173
}
```

Lista de control del servidor:

- Cortafuegos: abrir solo 22, 80 y 443.
- `sudo systemctl enable docker`: con `restart: unless-stopped`, los contenedores vuelven
  a iniciar tras un reinicio del servidor.
- Respaldo diario programado (§12.3) y copia fuera del servidor.
- Para una demostración académica en un servidor, activar la demo solo con una contraseña
  fuerte, compartida fuera del repositorio, y desactivarla al terminar.

> El ejemplo de Caddy es una configuración de referencia: no se ejecutó en la
> verificación de §15 porque requiere un dominio público.

## 12. Respaldo y restauración

### 12.1 Qué respaldar

| Elemento | Contiene | Método |
|---|---|---|
| Base de datos (`isoguia_db_data`) | Usuarios, organizaciones, evaluaciones, respuestas, reaperturas, catálogo | `pg_dump` en formato personalizado |
| Evidencias (`isoguia_evidence_data`) | Archivos adjuntos de evidencias (#16, disponibles desde `develop` `3302e51`; revisión de seguridad pendiente) | Archivo `tar.gz` del volumen |
| `deploy/.env` | Secretos y configuración | Copia cifrada fuera del repositorio |

La carpeta `respaldos/` de la raíz está en `.gitignore`. Los respaldos contienen datos
de organizaciones y cuentas: guardarlos fuera del equipo, con acceso restringido.

### 12.2 Crear un respaldo

Los comandos de §12 están escritos para bash (Linux, macOS, WSL o Git Bash). En Git
Bash para Windows, ejecutar antes `export MSYS_NO_PATHCONV=1` para que no convierta las
rutas internas de los contenedores (`/datos`, `/tmp/…`) en rutas de Windows.

```bash
mkdir -p respaldos
FECHA=$(date +%Y%m%d-%H%M)
isoguia exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/isoguia.dump'
isoguia cp db:/tmp/isoguia.dump "respaldos/isoguia-$FECHA.dump"
isoguia exec -T db rm /tmp/isoguia.dump
docker run --rm --user "$(id -u):$(id -g)" -v isoguia_evidence_data:/datos:ro \
  -v "${PWD}/respaldos:/respaldo" alpine tar czf "/respaldo/evidencias-$FECHA.tgz" -C /datos .
```

El volcado se genera dentro del contenedor y se copia con `compose cp`; no se redirige
la salida de `pg_dump` con `>` porque Windows PowerShell 5.1 altera la salida binaria.
`--user` hace que el `.tgz` pertenezca a la cuenta que ejecuta el respaldo y no a `root`.

### 12.3 Programar respaldos (servidor)

Guardar como `/opt/isoguia/respaldar.sh` (ajustar la ruta del repositorio), dar permiso
de ejecución con `chmod 700` y programarlo con `crontab -e`. Conserva 14 días.

```bash
#!/usr/bin/env bash
set -euo pipefail
cd /opt/isoguia/ISO-Guia-29110                 # raíz del repositorio en el servidor
dc() { docker compose -p isoguia --env-file deploy/.env -f deploy/docker-compose.yml "$@"; }
FECHA=$(date +%Y%m%d-%H%M)
mkdir -p respaldos
dc exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/isoguia.dump'
dc cp db:/tmp/isoguia.dump "respaldos/isoguia-$FECHA.dump"
dc exec -T db rm /tmp/isoguia.dump
docker run --rm --user "$(id -u):$(id -g)" -v isoguia_evidence_data:/datos:ro \
  -v "$PWD/respaldos:/respaldo" alpine tar czf "/respaldo/evidencias-$FECHA.tgz" -C /datos .
find respaldos \( -name 'isoguia-*.dump' -o -name 'evidencias-*.tgz' \) -mtime +14 -delete
```

```cron
0 2 * * * /opt/isoguia/respaldar.sh >> "$HOME/isoguia-respaldo.log" 2>&1
```

Comprobar la restauración al menos una vez por sprint en un proyecto aparte
(`-p isoguia-prueba`, con su propio `.env`), nunca sobre el entorno productivo.

### 12.4 Restaurar

Se usa tras perder el volumen, para migrar a otro equipo o para volver a un estado
anterior. `pg_restore --clean` reemplaza el contenido actual de la base.

```bash
isoguia down                                  # si se restaura sobre una instalación existente
isoguia up --no-start                         # crea contenedores y volúmenes sin iniciarlos
isoguia up -d --wait db                       # solo la base: el backend se inicia al final
isoguia cp respaldos/isoguia-AAAAMMDD-HHMM.dump db:/tmp/restaurar.dump
isoguia exec -T db sh -c \
  'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists --no-owner /tmp/restaurar.dump && rm /tmp/restaurar.dump'
docker run --rm -v isoguia_evidence_data:/datos -v "${PWD}/respaldos:/respaldo:ro" alpine \
  sh -c 'tar xzf /respaldo/evidencias-AAAAMMDD-HHMM.tgz -C /datos && chown -R 10001 /datos'
isoguia up -d --wait
```

Los volúmenes se crean con `up --no-start` y no con `docker volume create`: un volumen
creado a mano no lleva las etiquetas de Compose, que lo advierte en cada arranque y no lo
elimina con `down -v`. Sobre un volumen de evidencias existente, `tar` agrega y
sobrescribe archivos, pero no borra los que no están en el respaldo.
`chown -R 10001` devuelve los archivos al usuario del backend. Después ejecutar §7.
Flyway debe registrar `Schema "public" is up to date. No migration necessary.` si el
respaldo es de la misma versión, o aplicar solo las migraciones nuevas si es anterior.

## 13. Actualización y mantenimiento

### 13.1 Actualizar a una nueva versión

1. Respaldar (§12.2).
2. Obtener la versión:

   ```bash
   git fetch origin && git switch main && git pull --ff-only
   ```

3. Comparar variables nuevas de la plantilla con la configuración local. Sin salida, no
   faltan variables. Al actualizar desde el Sprint 2 aparece `SPRING_PROFILES_ACTIVE`:
   agregarla vacía, o con `demo` solo en una instalación de prueba (§8.2).

   ```bash
   diff <(grep -oE '^[A-Z_]+=' deploy/.env.example | sort) <(grep -oE '^[A-Z_]+=' deploy/.env | sort)
   ```

4. Reconstruir e iniciar. Flyway aplica las migraciones nuevas al arrancar:

   ```bash
   isoguia up -d --build --wait
   isoguia logs backend | grep -E "Successfully applied|up to date"
   ```

5. Ejecutar §7.

Desde la versión del Sprint 2 (`main` en `8c57750`), el arranque aplica V4 y V5, vuelve
a aplicar las repetibles que cambiaron y conserva los datos (verificado en §15.1). La
candidata incorpora además V6–V9; su aplicación sobre una instalación del Sprint 2 está
pendiente de la verificación de integración y no se deduce de la ejecución histórica.

**Reversión.** Volver al commit anterior no deshace las migraciones ya aplicadas. Para
revertir: `git switch --detach <commit-anterior>`, restaurar el respaldo del paso 1
(§12.4) y reconstruir.

### 13.2 Tareas periódicas

| Tarea | Frecuencia | Procedimiento |
|---|---|---|
| Revisar estado y salud | Diaria en servidor | `isoguia ps` y V-02 |
| Revisar errores | Semanal | `isoguia logs --since 168h backend \| grep -E "ERROR\|WARN"` |
| Respaldo | Diario y antes de cada actualización | §12.2 |
| Limpiar refresh tokens vencidos | Mensual | Consulta 3. El backend no tiene una tarea programada que los elimine. |
| Liberar espacio de imágenes | Después de actualizar | `docker image prune` (elimina las imágenes antiguas que quedaron sin etiqueta) |
| Rotar `AUTH_JWT_SECRET` | Si se sospecha exposición | Editar `deploy/.env` y `isoguia up -d --wait`. Los access tokens anteriores dejan de valer; el frontend obtiene uno nuevo con la cookie de refresh, que no depende de ese secreto. |
| Cambiar la contraseña de la base | Si se sospecha exposición | Consulta 4; después poner el mismo valor en `POSTGRES_PASSWORD` y `DB_PASSWORD` de `deploy/.env` e `isoguia up -d --wait`. |
| Actualizar PostgreSQL | Versiones menores: al reconstruir | Cambiar de versión mayor (16 → 17) exige respaldo y restauración en un volumen nuevo. |

```bash
# Consulta 3: refresh tokens vencidos
isoguia exec db psql -U isoguia -d isoguia -c "DELETE FROM token_refresco WHERE expira_en < now();"
# Consulta 4: nueva contraseña de la base (generarla con openssl rand -hex 24)
read -rs -p "Nueva contraseña de la base: " NUEVA; echo; export NUEVA
isoguia exec -T -e NUEVA db sh -c \
  'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -v clave="$NUEVA"' <<'SQL'
ALTER ROLE CURRENT_USER PASSWORD :'clave';
SQL
unset NUEVA
```

Docker conserva los registros de los contenedores sin límite por defecto. En servidor,
configurar la rotación del controlador de registros del daemon (`max-size`,
`max-file`).

## 14. Solución de errores

| Síntoma | Causa | Solución |
|---|---|---|
| `required variable AUTH_JWT_SECRET is missing a value: genere AUTH_JWT_SECRET localmente; no lo versione` (o el equivalente para `POSTGRES_PASSWORD` / `DB_PASSWORD`) | Variable obligatoria vacía, o Compose se ejecutó sin `--env-file deploy/.env` | Completar `deploy/.env` (§6) y usar la función `isoguia`. |
| El backend no arranca y Compose lo reinicia en bucle; registro: `AUTH_JWT_SECRET debe tener al menos 32 bytes (256 bits) para HS256.` | Secreto JWT demasiado corto | `openssl rand -hex 32` |
| El backend no arranca y Compose lo reinicia en bucle; registro: `AUTH_DEMO_ENABLED=true exige AUTH_DEMO_PASSWORD con al menos 12 caracteres.` | Demo activa sin contraseña válida | Definir `AUTH_DEMO_PASSWORD` o poner `AUTH_DEMO_ENABLED=false`. |
| Registro: `FATAL: password authentication failed for user "isoguia"` | `DB_PASSWORD` no coincide con la contraseña con que se **creó** el volumen | Igualar ambas variables. Si se cambió `POSTGRES_PASSWORD` después de crear el volumen, ese cambio no se aplicó: usar §13.2 o, en desarrollo, `isoguia down -v`. |
| `frontend` no inicia y `backend` queda `unhealthy` | El backend no arrancó | `isoguia logs backend` y buscar la causa en esta tabla. |
| El backend se reinicia en bucle (`isoguia ps`: `Restarting`); registro: `Detected applied migration not resolved locally: 03 checklist demo` y `Validate failed` | La base arrancó con `SPRING_PROFILES_ACTIVE=demo` y ahora arranca sin él | Volver a `SPRING_PROFILES_ACTIVE=demo` e `isoguia up -d --wait`. Para dejar de usar los datos sintéticos, ver §8.2. |
| **Listas de verificación** no muestra ítems | No hay checklist cargado: el normativo es #20 y el sintético requiere el perfil `demo` | En una instalación de prueba, `SPRING_PROFILES_ACTIVE=demo` (§8.2). |
| `failed to set up container networking … address already in use` / `port is already allocated` | Otro proceso ocupa 5173 u 8080 | Cambiar `FRONTEND_PORT` o `BACKEND_PORT`. Si cambia el del frontend, actualizar `CORS_ALLOWED_ORIGINS`. |
| El inicio de sesión responde 403 | El origen del navegador no está en `CORS_ALLOWED_ORIGINS` (por ejemplo `127.0.0.1` frente a `localhost`, otro puerto o una barra final) | Agregar el origen exacto e `isoguia up -d --wait`. |
| La sesión se pierde al recargar la página | `AUTH_REFRESH_COOKIE_SECURE=true` sobre HTTP: el navegador descarta la cookie | `false` en HTTP local; `true` solo con HTTPS. |
| Flyway: `Validate failed: Migrations have failed validation` / checksum mismatch | Se editó una migración `V` ya aplicada | Revertir la edición y publicar el cambio como una `V` nueva (§8.1). En desarrollo, también `isoguia down -v`. |
| Hibernate: `Schema-validation: missing column` / `missing table` | Una entidad no coincide con el esquema o falta una migración | Corregir el código o agregar la migración; no cambiar `ddl-auto`. |
| La construcción falla con `/bin/sh^M` o `./mvnw: not found` | `mvnw` con fin de línea CRLF | El repositorio fija `eol=lf` en `backend/.gitattributes`; volver a clonar o ejecutar `git checkout -- backend/mvnw`. |
| `npm ci` advierte `EBADENGINE`, o `npm run dev` / `npm run build` fallan al iniciar | Versión de Node no soportada por Vite o las dependencias | Usar Node 22.22.2+, 24.15+ o 26+ (§3.2). |
| Pruebas del backend: `Could not find a valid Docker environment` | Testcontainers no encuentra Docker | Iniciar Docker; la CI de GitHub ya lo tiene. |
| `permission denied while trying to connect to the Docker daemon socket` | La cuenta no está en el grupo `docker` | §3.1 |
| Registro: `Using generated security password` | Spring Boot configura un usuario en memoria por defecto | No se puede usar: HTTP Basic y el formulario de login están desactivados. Seguimiento en §15, observación O-02. |

## 15. Registro de verificación

### 15.1 Ejecución 1 — equipo del autor

| Campo | Valor |
|---|---|
| Fecha | 12 de diciembre de 2026 |
| Ejecutor | Carlos Caiza |
| Equipo | Arch Linux (kernel 7.3), 8 núcleos, 15 GiB de RAM |
| Herramientas | Docker 29.10.1, Compose 5.8.1, Git 2.56, Chromium (Playwright) para la parte de navegador |
| Código | Clon nuevo desde GitHub en una carpeta temporal y `.env` nuevo con secretos generados. Primero `main` en `8c57750` (Sprint 2); después `develop` en `9e9a012` con el ajuste de Compose de esta rama |
| Puertos | `FRONTEND_PORT=15173` y `BACKEND_PORT=127.0.0.1:18080`, porque 8080 estaba ocupado en el equipo; `CORS_ALLOWED_ORIGINS` ajustado al puerto del frontend |
| Tiempos | Construcción sin caché de las imágenes del proyecto: 2 min 5 s, con las imágenes base ya descargadas; `up` de una instalación limpia hasta servicios saludables: 28 s; arranque del backend: 7 s |

| Paso | Resultado |
|---|---|
| Instalación del Sprint 2 y actualización (§13.1) | Aprobado: respaldo previo, la comparación de variables muestra `SPRING_PROFILES_ACTIVE`; el arranque aplica V4 y V5, vuelve a aplicar R__01, R__02 y R__03 y conserva la organización y los usuarios. El backend arranca con `SPRING_PROFILES_ACTIVE` vacío. |
| §6 instalación limpia con `demo` y V-01…V-04 | Aprobado: `db` y `backend` `(healthy)`; `/`, `/organizaciones`, `/biblioteca`, `/evaluaciones`, `/historial` y `/tablero` responden 200 con la aplicación |
| V-05 migraciones | Aprobado: V1 a V5, R__01, R__02, R__02z, R__03 (relaciones) y R__03 (checklist demo), todas con `success = t` |
| V-06 catálogo | Aprobado: 1 familia, 14 normas, 19 relaciones, 1 apartado y 4 ítems |
| V-07 sesión | Aprobado vía API a través de Nginx: login 200, `/auth/me` 200, refresh con cookie 200; un `Origin` no permitido devuelve 403 |
| V-08 persistencia | Aprobado: organizaciones, evaluaciones y usuarios conservados tras `down`/`up`; Flyway: `Schema "public" is up to date` |
| V-09 biblioteca y fichas | Aprobado: API con 14 normas; prueba de navegador de la ficha 17/17 |
| V-10 evaluación | Aprobado: finalizar con ítems pendientes devuelve 409; con todo respondido queda finalizada, editarla devuelve 409, y el historial y el tablero muestran el resultado congelado. Prueba de navegador del historial (finalizar, cambio de checklist, comparar, reabrir y volver a finalizar, vista móvil) 24/24 |
| V-11 reportes | Aprobado dentro de la imagen Docker: PDF 1.6 y XLSX de 4 hojas, ambos 200; el consultor recibe 403 al exportar |
| §11 enlace a `127.0.0.1` | Aprobado: `BACKEND_PORT=127.0.0.1:18080` escucha solo en loopback |
| §12 respaldo y restauración | Aprobado con el esquema del Sprint 3: tras `down -v` y restauración coinciden organizaciones, evaluaciones, respuestas, reaperturas, usuarios e ítems; el archivo de evidencia sintético se restaura y el backend puede escribir en el volumen |
| §14 perfil `demo` retirado | Reproducido: sin `demo`, una base que arrancó con él deja el backend en reinicio con `Detected applied migration not resolved locally: 03 checklist demo`; al volver a `demo` arranca de nuevo |

La ejecución del 9 de diciembre (clon de `develop` en `231f4e0`) verificó además §9.2
(primer administrador y cuenta inactiva), §10 (ejecución nativa), el cambio de
contraseña de la base de §13.2 y los mensajes de §14. Esos procedimientos no cambiaron
en el Sprint 3, salvo la variable opcional del perfil `demo` en §10, y no se repitieron.

Observaciones de la verificación:

| Código | Observación | Tratamiento |
|---|---|---|
| O-01 | El volumen `evidence_data` se creaba a nombre de `root` y el usuario del backend (uid 10001) no podía escribir evidencias. | Corregido en `backend/Dockerfile` (PR #52). Un volumen creado antes de la corrección requiere `chown -R 10001` (§12.4). |
| O-02 | Spring Boot registra `Using generated security password` al arrancar: configura un usuario en memoria que no se usa. | Sigue presente el 12 de diciembre. No explotable (sin HTTP Basic ni formulario), pero imprime una contraseña en los registros. Se propone excluir esa autoconfiguración en la tarea de seguridad. |
| O-03 | Sin `-p`, el proyecto de Compose se llama `deploy`. | El manual y el README usan `-p isoguia` (§4). |
| O-04 | Compose no pasaba `SPRING_PROFILES_ACTIVE` al backend: una instalación con Docker no podía cargar el checklist sintético y no había ítems que evaluar. | Corregido en esta rama: `deploy/docker-compose.yml` y `deploy/.env.example` incluyen la variable, vacía por defecto. |
| O-05 | El perfil `demo` no se puede retirar de una base que ya arrancó con él (Flyway falla la validación). | Documentado en §8.2 y §14. Una corrección posible es permitir repetibles ausentes en Flyway (`ignore-migration-patterns`); queda a decisión del equipo. |

Esta ejecución es **histórica** (`develop` `9e9a012`) y no cubre V6–V9 ni la candidata
`ede7d00`. No se reutiliza como evidencia de la integración final ni de la administración.

### 15.2 Ejecución 2 — equipo distinto (criterio de aceptación de #27)

**Pendiente.** La ejecuta Erick Obando en su propio equipo como parte de #17, siguiendo
§6 y §7 sin ayuda del autor, y registra aquí el resultado.

| Campo | Valor |
|---|---|
| Fecha | |
| Ejecutor | |
| Sistema operativo y versión | |
| Docker / Compose | |
| Commit | |
| Tiempo total | |
| Pasos con dudas o fallos | |
| Resultado (Aprobado / Rechazado) | |

## 16. Trazabilidad

| Elemento | Relación con este manual | Estado |
|---|---|---|
| RNF-06 Portabilidad / CA-12 | Instalación limpia: §6, §7 y §15 | Ejecución del autor aprobada el 12/12 sobre el Sprint 3; falta la del equipo distinto (§15.2) |
| RNF-05 Mantenibilidad / CA-13 | README e instrucciones de instalación, actualización y mantenimiento | Este documento y el README actualizados |
| R-08 Instalación no reproducible (RSK-01) | Mitigación: procedimiento verificado desde un clon limpio y actualización desde el Sprint 2 | Mitigado parcialmente hasta §15.2 |
| #27 | Primera versión: PR #52 (integrada) | Cerrado; su seguimiento pasó a #15 |
| #15 | Actualización del Sprint 3: rama `docs/carlos-s3-manual-tecnico` | En revisión |
| #17 | Ejecución en un equipo distinto (§15.2) y revalidación final del manual | Pendiente, a cargo de Erick Obando |

## 17. Pendientes

Este manual se actualizará cuando cada entrega quede integrada en `develop`:

| Entrega | Actualización necesaria |
|---|---|
| #20 Checklist normativo | Conteos de apartados e ítems en §8.2 y V-06; aclarar si el perfil `demo` sigue siendo necesario. |
| #16 Evidencias | Límite de tamaño de archivos: Nginx acepta 1 MB por petición por defecto (`client_max_body_size`) y Spring Boot también limita las cargas *multipart*. Ambos deben configurarse en #16 y documentarse aquí. Verificar §12 con archivos reales. |
| #23 Administración | Sustituir el procedimiento SQL de §9.2 por la pantalla de usuarios. Con la administración de contenido, revisar §8.2. |
| Seguridad | Observación O-02. |
| Cierre (#17) | Ejecución 2 en equipo distinto (§15.2) y revalidación final del manual. |

Ya incorporados en esta versión: biblioteca y fichas (#12, #15), listas de verificación
(#13), métricas, tablero y reportes (#17, fase E), cierre, reapertura e historial (#15).

## 18. Referencias

- Caiza, C. (2026). *DIS-01 Diseño físico de la base de datos*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Caiza, C. (2026). *CAT-01 Catálogo inicial ISO/IEC 29110*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Jaguaco, J. (2026). *ARQ-01 Arquitectura inicial*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Grupo 1. (2026). *Plan de pruebas* y *Matriz de trazabilidad de pruebas*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Grupo 1. (2026). *Plan integral de desarrollo del proyecto ISO-Guía 29110* (v1.0).
- Docker Inc. (2026). *Docker Compose documentation*. <https://docs.docker.com/compose/>
- PostgreSQL Global Development Group. (2026). *PostgreSQL 16 documentation: pg_dump, pg_restore, pgcrypto*. <https://www.postgresql.org/docs/16/>
- Redgate. (2026). *Flyway documentation*. <https://documentation.red-gate.com/flyway>
- VMware Tanzu. (2026). *Spring Boot reference documentation*. <https://docs.spring.io/spring-boot/>
