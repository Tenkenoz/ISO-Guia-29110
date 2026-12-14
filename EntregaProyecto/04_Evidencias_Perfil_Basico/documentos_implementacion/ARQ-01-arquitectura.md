# ARQ-01 Arquitectura — ISO-Guía 29110

| Campo | Detalle |
|---|---|
| Producto | ARQ-01 Diseño |
| Proyecto | ISO-Guía 29110 (Grupo 1) |
| Autor de la línea base (v1.0) | Jonathan Jaguaco |
| Actualización Sprint 3 (v2.0) | Carlos Caiza |
| Revisor técnico | Carlos Caiza (v1.0); Erick Obando (v2.0) |
| Aprobación | Erick Obando |
| Sprint | 1 — Inicio y base del proyecto (v1.0); 3 — Integración (v2.0) |
| Rama | `docs/jonathan-arquitectura-base` (v1.0); `docs/carlos-s3-arquitectura-informe` (v2.0) |
| Issue | [#15](https://github.com/Tenkenoz/ISO-Guia-29110/issues/15): aporte de arquitectura al informe técnico |
| Versión verificada | `develop` en `9e9a012` (12 de diciembre de 2026) |
| Estado | v2.0 en revisión. Describe la arquitectura implementada; los módulos aún no integrados se marcan como pendientes. |

## Historial de versiones

| Versión | Fecha | Autor | Cambio |
|---|---|---|---|
| 1.0 | 29 de noviembre de 2026 | Jonathan Jaguaco | Arquitectura inicial: contexto, capas, módulos, seguridad y pila propuesta (PR #32). |
| 2.0 | 12 de diciembre de 2026 | Carlos Caiza | Arquitectura implementada al Sprint 3: capas y módulos reales, ciclo de vida de la evaluación, permisos confirmados en el código, despliegue con Docker Compose y desviaciones respecto de la v1.0. |

## Contenido

1. [Contexto del sistema](#1-contexto-del-sistema)
2. [Arquitectura por capas](#2-arquitectura-por-capas)
3. [Módulos de frontend y backend](#3-módulos-de-frontend-y-backend)
4. [Seguridad](#4-seguridad)
5. [Ciclo de vida de una evaluación](#5-ciclo-de-vida-de-una-evaluación)
6. [Despliegue](#6-despliegue)
7. [Decisiones de tecnología](#7-decisiones-de-tecnología)
8. [Cambios respecto de la línea base](#8-cambios-respecto-de-la-línea-base)
9. [Pendientes](#9-pendientes)
10. [Referencias](#10-referencias)

Los diagramas están en la carpeta [`diagramas/`](diagramas/). Cada uno se muestra como imagen y, debajo, se conserva su código fuente en Mermaid para poder editarlo.

---

## 1. Contexto del sistema

El diagrama de contexto muestra a ISO-Guía 29110 como una aplicación web única, sin detallar su estructura interna, junto con los actores que interactúan con ella y los datos que intercambian.

### 1.1 Actores

| Actor | Tipo | Interacción |
|---|---|---|
| Administrador | Persona | Gestiona organizaciones y consulta todas las evaluaciones. La gestión de normas, ítems y usuarios desde la aplicación (M7) está pendiente en [#23](https://github.com/Tenkenoz/ISO-Guia-29110/issues/23). |
| Evaluador | Persona | Registra organizaciones, responde las listas de verificación, finaliza o reabre sus evaluaciones y exporta sus reportes. Adjuntar evidencias está pendiente en [#16](https://github.com/Tenkenoz/ISO-Guia-29110/issues/16). |
| Consultor | Persona | Consulta fichas, tablero e historial sin modificar contenido ni exportar reportes. |
| Fuentes oficiales de la norma | Sistema externo | Recibe al usuario cuando este abre el enlace oficial de una norma. |

### 1.2 Diagrama

![Diagrama de contexto de ISO-Guía 29110](diagramas/diagrama-contexto.png)

<details>
<summary>Ver código fuente (Mermaid)</summary>

```text
flowchart TB
  FUE["Fuentes oficiales<br/>de la norma"]
  ADM["<b>Administrador</b>"]
  CON["<b>Consultor</b>"]
  EVA["<b>Evaluador</b>"]
  SYS(("<b>GUÍA WEB</b><br/>ISO 29110"))

  SYS -->|"Enlace a la norma"| FUE

  ADM -->|"normas, ítems, usuarios"| SYS
  SYS -->|"Confirmaciones, listados"| ADM

  CON -->|"credenciales, consulta"| SYS
  SYS -->|"fichas, resultados"| CON

  EVA -->|"organización, respuestas y evidencias"| SYS
  SYS -->|"Porcentajes, brechas y reportes"| EVA

  classDef actor fill:#AFA9FF,stroke:#534AB7,color:#26215C,stroke-width:2px
  classDef sistema fill:#2C2C2A,stroke:#2C2C2A,color:#ffffff,stroke-width:2px
  classDef externo fill:#AFA9FF,stroke:#534AB7,color:#26215C,stroke-width:2px

  class ADM,CON,EVA actor
  class SYS sistema
  class FUE externo

  linkStyle default stroke:#444441,stroke-width:1.5px
```

</details>

El diagrama de contexto se conserva de la v1.0: representa el alcance acordado del producto, incluidas las funciones aún pendientes (gestión de normas, ítems y usuarios; evidencias).

### 1.3 Flujos de información

- **Usuarios → sistema:** credenciales, organizaciones, respuestas de la lista de verificación y motivo de reapertura.
- **Sistema → usuarios:** fichas, porcentaje de cumplimiento, estado, brechas, historial, comparaciones y reportes PDF o XLSX.
- **Sistema → fuentes oficiales:** enlace a la ficha oficial de la norma. El flujo es unidireccional: el sistema no descarga ni almacena documentos oficiales, por respeto a los derechos de autor de ISO e IEC.

### 1.4 Alcance

Quedan fuera de este diagrama la base de datos y los módulos internos, que se detallan en las secciones siguientes.

---

## 2. Arquitectura por capas

El sistema separa tres capas, como exige la guía de la actividad (§4.8): presentación, lógica de negocio y datos. El contenido de las normas vive en la capa de datos, en tablas propias. Cada capa solo usa a la que tiene debajo; la presentación nunca accede a la base de datos.

### 2.1 Responsabilidades

| Capa | Implementación | Responsabilidad | Regla |
|---|---|---|---|
| Presentación | Aplicación React servida por Nginx (`frontend/`) | Vistas, navegación, formularios, gráficos, accesibilidad y formato de fechas en hora de Ecuador | No calcula porcentajes ni estados: muestra los que entrega la API. Oculta opciones según el rol, pero no decide permisos. |
| Lógica de negocio | API REST con Spring Boot (`backend/`), prefijo `/api/v1` | Autenticación, permisos, organizaciones, evaluaciones, fórmula, estados, brechas, historial y reportes | Toda regla y permiso se valida en el servidor. La fórmula está en un solo lugar (`MetricsCalculator`). |
| Datos | PostgreSQL 16 con migraciones Flyway | Esquema, integridad referencial, datos operativos y contenido de las normas | El esquema solo cambia por migraciones versionadas; Hibernate valida el esquema y no lo modifica (`ddl-auto=validate`). |

Dentro del backend, cada módulo sigue la misma división: un **controlador** recibe la petición y valida la entrada; un **servicio** aplica las reglas y los permisos; los **repositorios** (Spring Data JPA) y las consultas SQL con `JdbcTemplate` leen y escriben en la base. Las consultas de agregación de métricas, historial y reportes usan SQL directo con `JdbcTemplate`.

### 2.2 Contenido de las normas

La guía sugiere guardar el contenido de las normas y de las listas en la base de datos o en archivos JSON o YAML, para que el docente pueda revisarlo sin recompilar. El equipo eligió la base de datos:

- **Dónde está:** tablas `familia`, `norma`, `relacion_norma`, `apartado` e `item_verificacion` (ver [DIS-01](DIS-01-modelo-fisico.md)). Otra familia de normas se agrega con filas nuevas, sin cambiar código.
- **Cómo se carga:** scripts SQL repetibles de Flyway (`R__01` familia, `R__02` catálogo, `R__02z` mapa, `R__03` relaciones) versionados en Git. Flyway vuelve a aplicar un repetible cuando cambia su contenido.
- **Cómo se revisa:** el texto de cada ficha y su cita están en `R__02_catalogo_iso29110.sql` y se leen sin compilar nada. Cambiar ese archivo no exige recompilar el código Java, pero sí reconstruir la imagen del backend, porque los scripts viajan dentro del JAR. La edición desde la aplicación corresponde a M7 (pendiente en #23).
- **Listas académicas ampliadas:** R__04 carga78 ítems en14 partes (13 del ejemplo de Tabla7 y cinco por otra parte) sin perfil demo. Los fixtures antiguos se conservan inactivos; no se borran respuestas ni cierres históricos. Cada ítem conserva procedencia y revisión; la carga no se autoetiqueta VALIDADO ni equivale al texto íntegro ISO. Ampliación probada y en revisión PR72, no declarada desplegada.
- **Persistencia V11:** hosting gratuito puede almacenar bytes de evidencias en PostgreSQL con EVIDENCE_STORAGE_MODE=database; local puede usar filesystem protegido. Cambiar el modo no importa automáticamente archivos antiguos.

### 2.3 Diagrama

![Diagrama de capas de ISO-Guía 29110](diagramas/diagrama-capas.png)

<details>
<summary>Ver código fuente (Mermaid)</summary>

```text
flowchart TB
  subgraph FE["PRESENTACIÓN"]
    PRE["<b>Aplicación React</b><br/>Vistas, formularios y gráficos<br/>servida por Nginx"]
  end

  subgraph BE["LÓGICA DE NEGOCIO"]
    CTL["<b>Controladores REST</b><br/>Spring Boot · /api/v1<br/>validación de entrada"]
    SRV["<b>Servicios</b><br/>reglas, permisos,<br/>fórmula y estados"]
    REP["<b>Repositorios</b><br/>JPA y consultas SQL"]
  end

  subgraph ST["DATOS · PostgreSQL"]
    DAT[("<b>Datos operativos</b><br/>usuarios, organizaciones,<br/>evaluaciones, respuestas")]
    CON[("<b>Contenido</b><br/>familia, normas, relaciones,<br/>apartados e ítems")]
  end

  MIG["<b>Migraciones Flyway</b><br/>V1 a V5 y semillas R__"]

  PRE ==>|"JSON con token Bearer"| CTL
  CTL ==> SRV
  SRV ==> REP
  REP ==>|"SQL"| DAT
  REP ==>|"SQL"| CON
  MIG -.->|"crea el esquema<br/>y carga el contenido"| ST

  classDef presentacion fill:#0F6E56,stroke:#085041,color:#ffffff,stroke-width:2px
  classDef logica fill:#534AB7,stroke:#3C3489,color:#ffffff,stroke-width:2px
  classDef datos fill:#BA7517,stroke:#854F0B,color:#ffffff,stroke-width:2px
  classDef contenido fill:#5F5E5A,stroke:#2C2C2A,color:#ffffff,stroke-width:2px

  class PRE presentacion
  class CTL,SRV,REP logica
  class DAT datos
  class CON,MIG contenido

  style FE fill:#E1F5EE,stroke:#0F6E56,stroke-dasharray:6 4,color:#04342C
  style BE fill:#EEEDFE,stroke:#534AB7,stroke-dasharray:6 4,color:#26215C
  style ST fill:#FAEEDA,stroke:#BA7517,stroke-dasharray:6 4,color:#412402

  linkStyle default stroke:#534AB7,stroke-width:2px
```

</details>

---

## 3. Módulos de frontend y backend

La fórmula de cumplimiento vive solo en el backend, en `MetricsCalculator`: `100 × (C + 0,5 × P) / (T − NA)`, con los umbrales evaluados sobre el valor sin redondear (REQ-01 §5). Las métricas, el tablero, el historial, los reportes y el cierre de una evaluación usan esa misma clase, de modo que una sola batería de pruebas cubre todos los resultados que ve el usuario.

### 3.1 Módulos

| Módulo | Frontend (ruta · carpeta `frontend/src`) | Backend (paquete · rutas bajo `/api/v1`) | Estado |
|---|---|---|---|
| Transversal: sesión y roles | `/login`, rutas protegidas · `auth/` | `auth`, `config` · `POST /auth/login`, `/auth/refresh`, `/auth/logout`; `GET /auth/me` | Integrado (PR #44, #47, #50) |
| Organizaciones (RF-05) | `/organizaciones` · `organizations/` | `organizations` · `GET`/`POST /organizations`; `GET`/`PUT`/`DELETE /organizations/{id}` | Integrado (PR #48) |
| M1 Biblioteca y mapa | `/biblioteca` · `library/LibraryPage` | `catalog` · `GET /families`, `/catalog/map`, `/standards` | Integrado (PR #54) |
| M2 Fichas y M3 acceso oficial | `/biblioteca/:codigo` · `library/StandardPartPage` | `catalog` · `GET /standards/{id}` (ficha, fuentes, enlace, tipo de acceso y relaciones en ambos sentidos) | Integrado (PR #43, #53, #59, #60) |
| M4 Lista de verificación | `/evaluaciones` · `assessments/` | `catalog` · `GET /standards/{id}/checklist`; `assessments` · `GET`/`POST /assessments`, `GET /assessments/{id}`, respuestas, `finalize`, `reopen` | Integrado (PR #55; cierre y reapertura PR #61). Evidencias pendientes en #16; checklist normativo en #20 |
| M5 Métricas y tablero | `/tablero` · `dashboard/` | `reporting` · `GET /assessments/{id}/metrics`, `/assessments/{id}/gaps`, `/dashboard` | Integrado (PR #58) |
| M5 Historial y comparación (RF-14) | `/historial` · `history/` | `reporting` · `GET /assessments/history`, `/assessments/compare` | Integrado (PR #61); paginación y ajustes en PR #62 (en revisión) |
| M6 Reportes | Botón de exportación en `/tablero` | `reporting` · `GET /assessments/{id}/report?format=pdf\|xlsx` (PDFBox y Apache POI) | Integrado (PR #58) |
| M7 Administración | `/administracion` · `admin/` | `admin` · `GET`/`POST/PUT/DELETE /admin/families`, `/admin/standards`, apartados e ítems; `GET`/`POST/PUT/PATCH/DELETE /admin/users`; `GET /admin/audit` | Implementado en #23 (rama `feature/jonathan-s3-integral`); requiere revisión y merge |

El contrato de las 23 rutas implementadas está en [`docs/api/openapi-implemented.yaml`](../api/openapi-implemented.yaml); [`openapi.yaml`](../api/openapi.yaml) conserva el contrato completo planificado.

### 3.2 Diagrama

![Diagrama de módulos de frontend y backend](diagramas/diagrama-modulos.png)

<details>
<summary>Ver código fuente (Mermaid)</summary>

```text
flowchart LR
  subgraph FE["FRONTEND · React"]
    direction TB
    F0["<b>Login y rutas protegidas</b><br/>auth/"]
    F2["<b>Organizaciones</b><br/>organizations/"]
    F1["<b>Biblioteca, mapa y fichas</b><br/>M1, M2, M3 · library/"]
    F3["<b>Evaluaciones</b><br/>M4 · assessments/"]
    F4["<b>Tablero y reportes</b><br/>M5, M6 · dashboard/"]
    F5["<b>Historial</b><br/>M5 · history/"]
    F6["<b>Administración</b><br/>M7 · pendiente #23"]
  end

  subgraph BE["BACKEND · API REST /api/v1"]
    direction TB
    B0["<b>auth + config</b><br/>sesión, tokens y roles"]
    B2["<b>organizations</b>"]
    B1["<b>catalog</b><br/>familias, normas,<br/>mapa y checklist"]
    B3["<b>assessments</b><br/>respuestas, finalizar<br/>y reabrir"]
    B4["<b>reporting</b><br/>métricas, brechas, tablero,<br/>historial, PDF y XLSX"]
    B5["<b>MetricsCalculator</b><br/>fórmula y estados"]
  end

  F0 --> B0
  F2 --> B2
  F1 --> B1
  F3 --> B3
  F3 --> B1
  F4 --> B4
  F5 --> B4
  B3 -->|"instantánea al finalizar"| B4
  B4 --> B5

  classDef fe fill:#0F6E56,stroke:#085041,color:#ffffff,stroke-width:2px
  classDef be fill:#534AB7,stroke:#3C3489,color:#ffffff,stroke-width:2px
  classDef pendiente fill:#ffffff,stroke:#0F6E56,color:#04342C,stroke-width:2px,stroke-dasharray:5 4
  class F0,F1,F2,F3,F4,F5 fe
  class F6 pendiente
  class B0,B1,B2,B3,B4,B5 be

  style FE fill:#E1F5EE,stroke:#0F6E56,stroke-dasharray:6 4,color:#04342C
  style BE fill:#EEEDFE,stroke:#534AB7,stroke-dasharray:6 4,color:#26215C
  linkStyle default stroke:#534AB7,stroke-width:2px
```

</details>

---

## 4. Seguridad

La seguridad se aplica en el backend. La presentación oculta opciones según el rol, pero no decide: toda acción se valida en el servidor. Toda ruta que no está declarada en `SecurityConfig` se rechaza (`denyAll`).

### 4.1 Medidas

| Medida | Cómo se aplica | Requisito |
|---|---|---|
| Autenticación | Inicio de sesión con correo y contraseña. El servidor entrega un token de acceso JWT firmado con HS256 (30 min por defecto) y un token de renovación en una cookie `HttpOnly`, `SameSite=Strict` (30 días por defecto). | RNF-03 |
| Renovación | El token de renovación tiene 256 bits de entropía; en la base solo se guarda su hash SHA-256. Cada uso lo rota, y reutilizar uno ya rotado devuelve 401. | RNF-03 |
| Contraseñas | Hash BCrypt con coste 12; nunca en texto plano. | RNF-03 |
| Autorización | API sin estado: cada petición lleva el token y se valida contra el rol. Además, los servicios restringen al evaluador a sus propias evaluaciones. | RNF-03 |
| Origen de las peticiones | `OriginValidationFilter` exige que el encabezado `Origin` coincida exactamente con `CORS_ALLOWED_ORIGINS`; por eso CSRF se desactiva sin riesgo para la cookie de renovación. | RNF-03 |
| Validación y errores | La entrada se valida en el servidor (anotaciones de validación y reglas de cada servicio). Los errores se devuelven como `ProblemDetail` (RFC 9457) sin trazas internas. | RF-07 |
| Secretos | `AUTH_JWT_SECRET` y la contraseña de la base llegan por variables de entorno. `.env` no se versiona y la integración continua rechaza archivos de configuración secretos. | Plan del equipo |
| Exposición de red | Nginx reenvía `/api/` al backend, así que los usuarios solo necesitan el puerto del frontend. El backend publica `BACKEND_PORT` (8080 por defecto) para diagnóstico; MT-01 §11 recomienda `127.0.0.1:8080` para que no quede expuesto fuera del equipo. | MT-01 |
| Evidencias | Validación de tipo y tamaño de archivos. | RF-08, #16 |
| Administración | `/api/v1/admin/**` exige rol `ADMINISTRADOR` en `SecurityConfig` y `@PreAuthorize`; la API no depende de ocultar botones. Las bajas de normas/apartados/ítems son lógicas. | RF-15, M7 |
| Contraseñas de usuario | Alta y restablecimiento con BCrypt; mínimo 12 caracteres y límite de 72 bytes UTF-8. La API nunca devuelve el hash ni refleja contraseñas rechazadas. | RNF-03 |
| Auditoría | `administracion_auditoria` registra actor, acción, recurso y resumen; no guarda contraseñas, tokens ni valores completos. | RF-15 |
| Contraseña generada de Spring | Se excluyó `UserDetailsServiceAutoConfiguration`: la autenticación es JWT propia y no debe aparecer una contraseña aleatoria en los registros. | #52, RNF-03 |
| Cabeceras del navegador | Nginx agrega CSP, `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy` y `Permissions-Policy`; Spring envía `Cache-Control: no-store` en las respuestas autenticadas. | RNF-03, RNF-07 |
| Pipeline verificable | CI ejecuta pruebas backend, lint/pruebas/build frontend, validación OpenAPI, Gitleaks (contenido e historia), Trivy y revisión de dependencias. Los resultados deben consultarse en la ejecución real del PR. | Plan del equipo |

### 4.2 Permisos por rol

Confirmados en el código (`SecurityConfig` y servicios) en `develop` `9e9a012`:

| Acción | Administrador | Evaluador | Consultor |
|---|---|---|---|
| Consultar biblioteca, mapa y fichas (API pública de solo lectura) | Sí | Sí | Sí |
| Consultar organizaciones activas | Sí | Sí | Sí |
| Consultar organizaciones inactivas | Sí | No | No |
| Crear y editar organizaciones | Sí | Sí | No |
| Desactivar organizaciones | Sí | No | No |
| Crear evaluaciones, responder, finalizar y reabrir | Sí, todas (vía API) | Sí, las propias | No |
| Métricas, brechas, tablero, historial y comparación | Sí, todas | Sí, las propias | Sí, todas (solo lectura) |
| Exportar reportes PDF y XLSX | Sí | Sí, las propias | No (403) |
| Gestionar normas, ítems y usuarios | Sí (`/admin/**`) | No (403) | No (403) |
| Consultar auditoría administrativa | Sí | No | No |

En la interfaz, la pantalla de evaluaciones solo aparece para el evaluador; el administrador conserva el acceso por API.

---

## 5. Ciclo de vida de una evaluación

Una evaluación relaciona una organización, una norma y el evaluador que la creó. Su resultado se trata de dos formas según su estado (REQ-01 RN-08, DIS-01 §3.8):

| Estado | Resultado | Quién puede pasar al siguiente estado |
|---|---|---|
| En curso (`cerrada_en` nulo) | Se calcula en vivo sobre el checklist activo cada vez que se consulta. | Finalizar: el evaluador propietario o el administrador, solo con todos los ítems respondidos (si falta alguno, 409). |
| Finalizada | Instantánea: porcentaje, estado y contadores se guardan al finalizar. Métricas, tablero, historial y reportes usan esos valores aunque después cambie el checklist. Editar respuestas devuelve 409. | Reabrir: el evaluador propietario o el administrador, con motivo obligatorio. |
| Reabierta | La instantánea anterior se copia a `evaluacion_reapertura` (V5) con el motivo, quién reabrió y cuándo; la evaluación vuelve a estar en curso. | Finalizar de nuevo. |

Las fechas se guardan en UTC y la presentación las muestra en hora de Ecuador (`America/Guayaquil`, `dd/MM/yyyy HH:mm`). El filtro de fechas del historial usa el día de inicio de la evaluación en esa zona.

![Ciclo de vida de una evaluación](diagramas/diagrama-ciclo-evaluacion.png)

<details>
<summary>Ver código fuente (Mermaid)</summary>

```text
stateDiagram-v2
  direction LR
  state "<b>En curso</b><br/>respuestas editables<br/>resultado calculado en vivo" as EnCurso
  state "<b>Finalizada</b><br/>solo lectura<br/>resultado congelado (instantánea)" as Finalizada

  [*] --> EnCurso: crear<br/>organización + norma
  EnCurso --> Finalizada: finalizar<br/>todos los ítems respondidos
  Finalizada --> EnCurso: reabrir con motivo<br/>instantánea a evaluacion_reapertura

  classDef curso fill:#0F6E56,stroke:#085041,color:#ffffff,stroke-width:2px
  classDef fin fill:#534AB7,stroke:#3C3489,color:#ffffff,stroke-width:2px
  class EnCurso curso
  class Finalizada fin
```

</details>

---

## 6. Despliegue

La instalación de referencia usa Docker Compose con el proyecto `isoguia`; los pasos completos, las variables y la verificación están en el [manual técnico MT-01](../manual-tecnico/MT-01-manual-tecnico.md).

| Servicio | Imagen | Función |
|---|---|---|
| `frontend` | `nginxinc/nginx-unprivileged:1.27-alpine` con la compilación de React | Sirve la aplicación en el puerto interno 8080 y reenvía `/api/` al backend. Corre sin privilegios de root. Puerto `FRONTEND_PORT`. |
| `backend` | Eclipse Temurin 21 JRE; usuario sin privilegios (uid 10001) | API REST. Al arrancar aplica las migraciones Flyway. Puerto `BACKEND_PORT` (8080 por defecto), recomendado en `127.0.0.1`. |
| `db` | `postgres:16-alpine` | Base de datos, con volumen `db_data`. |
| Volúmenes | `db_data`, `evidence_data` | Persistencia de la base y de los archivos de evidencia (este último, preparado para #16). |

Los servicios arrancan en orden por sus comprobaciones de salud: `db` → `backend` (`/actuator/health`) → `frontend`. Los reportes PDF usan las fuentes estándar de PDFBox, por lo que la imagen no necesita fuentes del sistema.

![Despliegue con Docker Compose](diagramas/diagrama-despliegue.png)

<details>
<summary>Ver código fuente (Mermaid)</summary>

```text
flowchart TB
  NAV["<b>Navegador</b>"]

  subgraph HOST["Docker Compose · isoguia"]
    direction TB
    FE["<b>frontend</b><br/>Nginx 1.27<br/>aplicación React + proxy /api/"]
    BE["<b>backend</b><br/>Temurin 21 JRE<br/>Spring Boot · puerto 8080"]
    DB[("<b>db</b><br/>PostgreSQL 16")]
    V2[("volumen<br/>evidence_data")]
    V1[("volumen<br/>db_data")]
  end

  NAV ==>|"FRONTEND_PORT"| FE
  NAV -.->|"BACKEND_PORT<br/>diagnóstico, 127.0.0.1"| BE
  FE ==>|"/api/ → backend:8080"| BE
  BE ==>|"JDBC 5432"| DB
  BE --- V2
  DB --- V1

  classDef fe fill:#0F6E56,stroke:#085041,color:#ffffff,stroke-width:2px
  classDef be fill:#534AB7,stroke:#3C3489,color:#ffffff,stroke-width:2px
  classDef db fill:#BA7517,stroke:#854F0B,color:#ffffff,stroke-width:2px
  classDef vol fill:#5F5E5A,stroke:#2C2C2A,color:#ffffff,stroke-width:2px
  classDef ext fill:#AFA9FF,stroke:#534AB7,color:#26215C,stroke-width:2px
  class FE fe
  class BE be
  class DB db
  class V1,V2 vol
  class NAV ext

  style HOST fill:#F7F7F5,stroke:#5F5E5A,stroke-dasharray:6 4,color:#2C2C2A
  linkStyle default stroke:#534AB7,stroke-width:2px
```

</details>

---

## 7. Decisiones de tecnología

La pila base fue confirmada por el equipo al cierre del Sprint 1 (issue [#36](https://github.com/Tenkenoz/ISO-Guia-29110/issues/36), 2 de diciembre de 2026): **React + Spring Boot + PostgreSQL + JWT + Docker Compose**. La tabla registra lo implementado al Sprint 3, con las versiones de `develop` `9e9a012`.

### 7.1 Decisiones

| Componente | Opción implementada | Alternativas | Justificación | Estado |
|---|---|---|---|---|
| Frontend | React 19, TypeScript, Vite 8, React Router 7 | Vue, Angular, Blazor | Interfaz por componentes; permite reutilizar vistas y aplicar accesibilidad (RNF-07) | Implementada |
| Backend | Spring Boot 4.2 sobre Java 21 | Node.js/Express, FastAPI, Django, ASP.NET | API REST que concentra la lógica, los permisos y la fórmula de cumplimiento; Spring Security para autenticación y roles | Implementada |
| Base de datos | PostgreSQL 16 | SQLite, MySQL | Modelo relacional con integridad entre normas, ítems, evaluaciones y respuestas; persistencia (RNF-02) | Implementada |
| Esquema y contenido | Flyway: migraciones versionadas V1 a V5 y semillas repetibles | Hibernate `ddl-auto=update`, archivos JSON o YAML | Cambios del esquema revisables en Git y reproducibles en cualquier equipo; el contenido queda en tablas con claves foráneas, no en el código | Implementada |
| Autenticación | JWT (Nimbus JOSE) con token de renovación en cookie | Sesiones en servidor | Permite validar el rol en cada petición sin estado en el servidor (RNF-03) | Implementada |
| Reportes | Apache PDFBox 3 (PDF) y Apache POI 5 (XLSX) | JasperReports, generación en el navegador | Bibliotecas Java maduras y sin servicios externos; el reporte sale del mismo cálculo que el tablero (RF-13) | Implementada |
| Documentación de la API | Contrato OpenAPI 3 escrito a mano (`docs/api/`) | Swagger UI generado, Postman | Separa el contrato planificado del implementado y se revisa en cada PR | Implementada |
| Instalación | Docker Compose | Instalación manual | Instalación reproducible en otro equipo (RNF-06); la ejecución nativa queda documentada en MT-01 §10 | Implementada |
| Control de versiones | Git y GitHub con ramas por tarea y PR hacia `develop` | — | Historial de commits por integrante y revisión por otro integrante | Implementada |
| Integración continua | GitHub Actions: pruebas del backend con PostgreSQL real (Testcontainers), lint, pruebas y compilación del frontend, y rechazo de secretos | — | Cada PR ejecuta las pruebas antes de la revisión | Implementada |
| Pruebas | JUnit 5 y Testcontainers; Vitest y Testing Library; pruebas de navegador con Playwright | — | La guía valora pruebas automatizadas del cálculo (§4.8); el backend se prueba contra el mismo motor de producción | Implementada |

### 7.2 Criterios de elección

- Que el equipo conozca la tecnología o pueda aprenderla en el plazo.
- Que permita pruebas automatizadas del cálculo de cumplimiento.
- Que se instale y ejecute en otro equipo siguiendo el manual técnico.

---

## 8. Cambios respecto de la línea base

| Tema | v1.0 (Sprint 1) | Implementado (Sprint 3) | Motivo |
|---|---|---|---|
| Contenido de las normas | Normas y checklists en JSON o YAML, o en tablas | En tablas de PostgreSQL, cargadas por scripts repetibles de Flyway (§2.2) | Una sola fuente con integridad referencial; las relaciones entre partes y las respuestas apuntan a filas, no a archivos |
| Permisos | Propuesta inicial; el consultor veía tablero y reportes | Confirmados en el código (§4.2): el consultor consulta pero no exporta, y el evaluador solo ve sus evaluaciones | Decisión del equipo en la fase E (#17, PR #58) |
| Catálogo | Consulta tras iniciar sesión | La API del catálogo es pública y de solo lectura; la interfaz sigue pidiendo sesión | Decisión de la API de autenticación (PR #47): el catálogo no contiene datos personales |
| Evaluaciones | Respuestas y cálculo | Se agregan finalizar (instantánea) y reabrir con motivo auditado (§5) | RF-14 exige comparar resultados que no cambien después |
| Documentación de la API | Swagger/OpenAPI (propuesta) | Contrato OpenAPI escrito a mano | Sin dependencias adicionales en tiempo de ejecución |
| Integración continua | Propuesta | GitHub Actions en cada PR | Plan del equipo |

---

## 9. Pendientes

- [x] Pila base confirmada: React, Spring Boot, PostgreSQL, JWT y Docker Compose (Sprint 1, #36).
- [x] Revisión técnica de la v1.0 (Carlos Caiza, PR #32).
- [x] Tabla de permisos por rol confirmada en el código (§4.2).
- [ ] M7 Administración: gestión de normas, ítems y usuarios ([#23](https://github.com/Tenkenoz/ISO-Guia-29110/issues/23)).
  Implementación en rama `feature/jonathan-s3-integral`; pendiente revisión ajena y merge a `develop`.
- [ ] Evidencias y acciones de mejora en la lista de verificación ([#16](https://github.com/Tenkenoz/ISO-Guia-29110/issues/16)).
- [ ] Checklist normativo en lugar del checklist sintético de demostración ([#20](https://github.com/Tenkenoz/ISO-Guia-29110/issues/20)).
- [ ] Observaciones de despliegue O-02 y O-05 del MT-01 §15.1.
- [ ] Revisión de la v2.0 por Erick Obando y actualización de §3 y §4.2 cuando se integren #16 y #23.

---

## 10. Referencias

- Caiza, C. (2026). *DIS-01 Diseño físico de la base de datos*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Caiza, C. (2026). *MT-01 Manual técnico de instalación*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Caiza, C. (2026). *REQ-01 Especificación de requisitos y modelo de datos*. Repositorio `Tenkenoz/ISO-Guia-29110`.
- Escuela Superior Politécnica del Ejército. (2026). *Guía de actividad práctica, proyecto final parcial 2*, §4.8.
- Jaguaco, J. (2026). *ARQ-01 Arquitectura inicial* (v1.0). Repositorio `Tenkenoz/ISO-Guia-29110`, PR #32.

---

## 11. Actualización Sprint 3 — administración, accesibilidad y CI (#23)

Esta sección documenta la entrega de Jonathan Jaguaco sobre
`feature/jonathan-s3-integral`, sin reescribir el historial anterior.

### 11.1 Administración y RBAC

- API `/api/v1/admin/**` con CRUD de familias, normas, apartados, ítems y
  usuarios/roles. `SecurityConfig` exige `ROLE_ADMINISTRADOR` y cada controlador
  repite la restricción con `@PreAuthorize`; evaluador y consultor reciben 403.
- La baja de normas, apartados e ítems es lógica (`activo=false`) para conservar
  respuestas, evaluaciones y evidencias. Una familia solo se elimina si no tiene
  normas (si las tiene, 409).
- Las contraseñas se cifran con el `PasswordEncoder` BCrypt existente. El
  servidor impide la auto-baja del administrador y la eliminación del último
  administrador activo.
- `administracion_auditoria` (V9) guarda actor, acción, recurso, identificador y
  un resumen; no guarda contraseñas ni tokens.
- La interfaz `/administracion` usa pestañas y formularios accesibles. No es la
  autoridad: cualquier intento directo a la API se valida en el servidor.

### 11.2 Frontend y accesibilidad

- Enlace «Saltar al contenido principal», foco visible, foco programático al
  contenido en cada navegación SPA y `document.title` por ruta.
- Pestañas con `role="tablist"`, navegación por flechas/Home/End y paneles
  etiquetados.
- Formularios con `label`, `aria-invalid`, `aria-describedby`, mensajes
  `role="alert"` y estados `role="status"`. Tablas con `caption` y `scope`.
- Estados vacíos, error y carga explícitos en administración; tablas con
  desplazamiento local en móvil y rejillas que colapsan a una columna.
- Se conserva el flujo RNF-01: marcar un ítem desde la ficha sigue requiriendo
  menos de tres clics.

### 11.3 Pipeline y endurecimiento

- CI: pruebas backend con PostgreSQL real (Testcontainers), lint/pruebas/build
  frontend, validación de los tres contratos OpenAPI, Gitleaks sobre contenido e
  historia y Trivy; npm audit cubre el lockfile del frontend. La revisión de
  cambios de dependencias de GitHub no se ejecuta porque el gráfico de
  dependencias del repositorio no está habilitado y la cuenta no tiene
  administración para activarlo.
- Nginx no privilegiado, cabeceras de seguridad, CSP y fallback SPA conservado;
  Spring mantiene `no-store` en las respuestas autenticadas.
- Se excluyó `UserDetailsServiceAutoConfiguration` para no generar la contraseña
  aleatoria de Spring que se anotó en #52.
- `deploy/verificar-despliegue.sh` comprueba salud, recarga SPA, login y 403/401
  de RBAC sin imprimir secretos.

**Límites:** esta sección no declara una auditoría de vulnerabilidades ejecutada
en el equipo local; los escáneres se ejecutan en CI. La revisión de pares y el
merge a `develop` son el gate J y deben registrarse con SHA/PR. El contenido
normativo completo y el QA global siguen en #16/#20/#17.


---
