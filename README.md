# ISO-Guía 29110

Aplicación web para consultar la familia ISO/IEC 29110 y realizar autoevaluaciones organizacionales con respuestas, evidencias, acciones de mejora y reportes trazables.

Proyecto académico del Grupo 1 para **Aseguramiento de la Calidad del Software**, Universidad de las Fuerzas Armadas ESPE.

[Aplicación publicada](https://iso-guia-29110-web.onrender.com) · [Informe técnico](docs/informe-tecnico/informe-integracion-candidato.pdf) · [Manuales](#documentación-y-entregables) · [Entrega técnica](docs/entrega/README.md) · [Entrega conjunta](EntregaProyecto/Entrega_conjunta.pdf) · [Contribuir](CONTRIBUTING.md)

## Qué permite hacer

El recorrido principal es:

**Biblioteca → ficha de norma → organización → evaluación → respuestas y evidencias → acciones de mejora → resultados e historial → PDF/XLSX.**

| Módulo de la actividad | Funcionalidad implementada |
|---|---|
| **M1 · Biblioteca** | Consultar, buscar y navegar el catálogo de 14 partes y sus relaciones. |
| **M2 · Fichas** | Revisar propósito, destinatarios, aplicación y referencia de cada parte. |
| **M3 · Acceso a documentos** | Abrir la fuente oficial con su condición de acceso; no redistribuir normas protegidas. |
| **M4 · Listas de verificación** | Registrar C/P/NC/NA, observaciones, responsables y evidencias de archivo o enlace. |
| **M5 · Tablero** | Consultar cumplimiento, estados, brechas, acciones, historial y comparación de evaluaciones. |
| **M6 · Reportes** | Exportar evaluaciones a PDF y XLSX, con resumen, respuestas, evidencias y acciones. |
| **M7 · Administración** | Gestionar contenido, usuarios, roles y auditoría con controles en el servidor. |

El sistema calcula `((C + 0,5 × P) / (T − NA)) × 100`. Si todos los ítems son NA, muestra **Sin ítems aplicables**, sin porcentaje; no convierte ese caso en cero ni lo incluye en promedios. Los cierres conservan la membresía de ítems de V10 para mantener resultados históricos coherentes.

> Es una herramienta de autoevaluación académica, no una certificación ni un dictamen de conformidad ISO. Los casos de ejemplo utilizan datos sintéticos.

## Versión publicada y contenido de esta rama

Corte de estado: **13 de diciembre de 2026**.

| Estado | Referencia verificable |
|---|---|
| Base publicada | `main` en `b00a7b6`; PR #70/#71 integrados, con persistencia V11 de evidencias en PostgreSQL. |
| Ampliación de checklists | [PR #72](https://github.com/Tenkenoz/ISO-Guia-29110/pull/72) hacia `develop`; código funcional probado en `9441b38`. Su integración y promoción requieren revisión independiente. |
| Contenido ampliado probado | **78 ítems académicos para 14 partes:** 13 paráfrasis del ejemplo de Tabla 7 del Perfil Básico y cinco controles de preparación por cada otra parte. |

La existencia de los documentos de esta rama **no significa que Render ya tenga la ampliación**. El estado de revisión y CI se consulta en el PR; no se reutilizan aprobaciones de PR anteriores.

Los ítems conservan su fuente y estado de revisión. No se autoetiquetan como `VALIDADO` ni se presentan como todas las tareas del texto íntegro ISO. La semilla ampliada conserva las ediciones administrativas al reaplicarse. Los fixtures demo anteriores quedan inactivos, sin borrar respuestas, evidencias o cierres históricos. Ver [procedencia y alcance](docs/evidencias-iso29110/CHK-01-checklists-normativos.md) y [cobertura por parte](docs/testing/evidence/s3-checklists/checklist-coverage.json).

## Acceso al sistema

- **Frontend:** https://iso-guia-29110-web.onrender.com
- **Backend:** https://iso-guia-29110-api.onrender.com
- **Salud del backend:** https://iso-guia-29110-api.onrender.com/actuator/health

Para la demostración se abre el frontend. Las credenciales de prueba se entregan por un medio privado; no se publican en el README, las diapositivas ni el repositorio. La comprobación de acceso del docente se registra por separado de la disponibilidad del despliegue.

### Roles

| Rol | Uso principal en la interfaz |
|---|---|
| **Administrador** | Administrar contenido, usuarios y roles; revisar auditoría y consultar resultados, historial y reportes. |
| **Evaluador** | Registrar organizaciones, crear y responder evaluaciones propias, adjuntar evidencias, gestionar acciones, finalizar/reabrir y exportar resultados. |
| **Consultor** | Consultar biblioteca, tablero e historial; sin edición administrativa ni exportación. |

La tabla resume la navegación disponible, no sustituye los permisos de cada endpoint. El servidor valida rol, propietario y estado de la evaluación; ocultar un botón no autoriza una operación. Ver [permisos de la interfaz](frontend/src/auth/permisos.ts) y [seguridad del servidor](backend/src/main/java/ec/edu/espe/isoguia/config/SecurityConfig.java).

## Arquitectura y tecnologías

```mermaid
flowchart LR
    U[Usuario en navegador] --> F[React + TypeScript]
    F -->|API HTTP /api/v1| B[Spring Boot + Java 21]
    B -->|JPA / Flyway| D[(PostgreSQL)]
    B --> E[Archivos de evidencia]
```

| Componente | Implementación |
|---|---|
| Interfaz | React, TypeScript, Vite y React Router. |
| API y reglas de negocio | Spring Boot, Java 21, Spring Security y JPA. |
| Autenticación | Access token JWT en memoria y refresh token en cookie HttpOnly; contraseñas con BCrypt. |
| Datos | PostgreSQL y migraciones Flyway V1–V11; semillas repetibles para catálogo y checklists. |
| Evidencias | `filesystem` con volumen persistente en local, o `database` con bytes en PostgreSQL mediante V11. |
| Despliegue | Docker Compose/Nginx en local; frontend/backend en Render y PostgreSQL en Supabase para la publicación. |
| Verificación | JUnit/Testcontainers, Vitest/Testing Library, HTTP/Chromium y contratos OpenAPI. |

En hosting con disco efímero se utiliza `EVIDENCE_STORAGE_MODE=database`. Cambiar de modo no importa automáticamente los archivos antiguos: respaldar y verificar su recuperación. Diseño y esquema en [ARQ-01](docs/evidencias-iso29110/ARQ-01-arquitectura.md) y [DIS-01](docs/evidencias-iso29110/DIS-01-modelo-fisico.md).

<details>
<summary>Ver captura del tablero con datos sintéticos — ejecución local</summary>

<img src="docs/manual-usuario/capturas/tablero.png" alt="Tablero de una organización sintética con resultado, filtros y desglose por apartado" width="720">

La captura documenta una ejecución local; no prueba que la misma evaluación esté cargada en el despliegue público.

</details>

## Instalación local con Docker Compose

### 1. Requisitos

- Git, Docker Engine y Docker Compose v2 con soporte de `--wait`.
- Puertos `5173` y `8080` libres, o puertos alternativos configurados en `.env`.
- Para desarrollo nativo y pruebas: **JDK 21 completo** (`javac`), Node.js **22.12 o superior compatible con el proyecto**, npm y Docker para Testcontainers.

### 2. Configurar el entorno

Desde la raíz del repositorio:

```bash
# Crear la configuración solo si aún no existe; conservar una instalación previa.
[ -f deploy/.env ] || cp deploy/.env.example deploy/.env

# Generar el secreto JWT y guardar el resultado únicamente en deploy/.env.
openssl rand -hex 32
```

Editar `deploy/.env` antes de arrancar:

| Variable | Configuración para una demostración local por HTTP |
|---|---|
| `POSTGRES_PASSWORD` y `DB_PASSWORD` | La misma contraseña local robusta; sustituir los valores de ejemplo. |
| `AUTH_JWT_SECRET` | El secreto recién generado; no existe un secreto productivo por defecto. |
| `AUTH_REFRESH_COOKIE_SECURE` | `false` solo en HTTP local; `true` en HTTPS/producción. |
| `AUTH_DEMO_ENABLED` | `true` únicamente si se desean crear cuentas sintéticas de prueba. |
| `AUTH_DEMO_PASSWORD` | Contraseña local de al menos 12 caracteres cuando se habilitan esas cuentas. |
| `SPRING_PROFILES_ACTIVE` | Vacío para cargar el catálogo y los checklists académicos ampliados de esta rama. |
| `CORS_ALLOWED_ORIGINS` | Origen exacto de la interfaz; por defecto `http://localhost:5173`. Ajustarlo si cambia host o puerto. |

Las cuentas opt-in son `admin@demo.local`, `evaluador@demo.local` y `consultor@demo.local`. No tienen una contraseña fija versionada. El inicializador crea cuentas inexistentes; **no restablece contraseñas de usuarios que ya existan**. Desactivar la creación demo en producción.

`AUTH_DEMO_ENABLED` controla usuarios, mientras el perfil Spring `demo` controla fixtures antiguos: son mecanismos distintos. No hace falta activar ese perfil para usar los 78 ítems académicos de esta rama. Si una base ya lo utilizaba, conservar su configuración de ubicaciones Flyway y seguir el procedimiento de actualización de [MT-01 §8.2](docs/manual-tecnico/MT-01-manual-tecnico.md#82-semillas); no quitarla a ciegas ni borrar el historial de migraciones.

### 3. Arrancar y comprobar

```bash
docker compose -p isoguia --env-file deploy/.env -f deploy/docker-compose.yml config --quiet
docker compose -p isoguia --env-file deploy/.env -f deploy/docker-compose.yml up -d --build --wait
docker compose -p isoguia --env-file deploy/.env -f deploy/docker-compose.yml ps
curl --fail http://localhost:8080/actuator/health
```

Abrir **http://localhost:5173** e iniciar sesión con la cuenta configurada localmente. Compose levanta los servicios `db`, `backend` y `frontend`; Flyway aplica las migraciones. Nginx reenvía `/api/v1` y admite recarga de las rutas de la SPA.

Para detener sin borrar los datos:

```bash
docker compose -p isoguia --env-file deploy/.env -f deploy/docker-compose.yml stop
```

Los volúmenes `db_data` y `evidence_data` conservan los datos locales. **No eliminar volúmenes para una actualización ordinaria.** Instalación nativa, respaldos, recuperación y diagnóstico: [manual técnico PDF](docs/manual-tecnico/MT-01-manual-tecnico.pdf).

## Pruebas y evidencia reproducible

Desde la raíz del repositorio, con las dependencias anteriores disponibles:

```bash
# Backend: incluye migraciones e integración PostgreSQL con Testcontainers.
(cd backend && ./mvnw -B clean verify)

# Frontend: lint, pruebas y build de producción.
(cd frontend && npm ci && npm run lint && npm test && npm run build)

# Contratos implementados y planificados.
python3 scripts/validar-contrato.py
```

Resultados registrados sobre el código `9441b38`, no una ejecución nueva por leer este archivo:

| Verificación | Resultado registrado | Evidencia |
|---|---|---|
| Backend | 125 pruebas, sin fallos/errores/omitidas | [Resumen de verificación](docs/testing/evidence/s3-checklists/verification-summary.json) |
| Frontend | 140 pruebas; lint sin errores y 19 advertencias; build correcto | [IP-01](docs/testing/IP-01-INTEGRACION-FINAL.md) |
| Flujo integrado | 36 comprobaciones HTTP/Chromium/PostgreSQL, reinicio y lectura de PDF/XLSX | [Resultado del harness](docs/testing/evidence/s3-checklists/acceptance.json) |
| Documentos | Cinco regresiones de informe y generación del manual PDF | [Pruebas documentales](tests/docs/) |
| Rendimiento | 220 muestras locales; medición en `80f0e2e` antes del endurecimiento de reaplicación | [CSV](docs/testing/evidence/s3-checklists/rnf04-muestras.csv) · [JSON](docs/testing/evidence/s3-checklists/rnf04-diagnostico.json) |

La medición local **no acredita RNF-04 de laboratorio**. Entorno, método, percentiles y límites están en el [protocolo de medición](docs/testing/RNF04-MEDICION-LABORATORIO.md). Para repetir el flujo completo y las pruebas documentales, consultar [IP-01](docs/testing/IP-01-INTEGRACION-FINAL.md) y [la entrega técnica](docs/entrega/README.md).

## Documentación y entregables

Esta entrada corresponde a los **siete entregables de la Tabla 9** de la guía de actividad; no sustituye su revisión ni la aceptación real.

| N.º | Entregable solicitado | Dónde consultarlo |
|---|---|---|
| 1 | Código fuente e historial de todos los integrantes | Este repositorio y su historial de commits; [normas de contribución](CONTRIBUTING.md). |
| 2 | Sistema funcional y usuario de prueba para el docente | [Aplicación publicada](https://iso-guia-29110-web.onrender.com); acceso privado y [controles de entrega](docs/entrega/CHECKLIST-ENTREGA.md). |
| 3 | Informe técnico PDF: introducción, requisitos, arquitectura, datos, tecnología y pruebas | [PDF](docs/informe-tecnico/informe-integracion-candidato.pdf) · [Markdown](docs/informe-tecnico/informe-integracion-candidato.md) · [LaTeX](docs/informe-tecnico/informe-integracion-candidato.tex). |
| 4 | Evidencias del Perfil Básico: enunciado, plan, actas, cambios, pruebas y aceptación | [Carpeta GP/IS](docs/evidencias-iso29110/) · [IP-01](docs/testing/IP-01-INTEGRACION-FINAL.md) · [Acta preparada, sin firmas inventadas](docs/entrega/ACT-ACE-candidata.md). |
| 5 | Manual de usuario y manual técnico de instalación, PDF | [Usuario](docs/manual-usuario/manual-usuario.pdf) · [Técnico](docs/manual-tecnico/MT-01-manual-tecnico.pdf) · [Administrador](docs/manual-administrador/MANUAL-ADMINISTRADOR.pdf). |
| 6 | Reporte de una organización ejemplo generado por el sistema | [PDF](docs/testing/evidence/s3-checklists/evaluacion-sintetica.pdf) · [XLSX](docs/testing/evidence/s3-checklists/evaluacion-sintetica.xlsx). |
| 7 | Presentación y demostración en vivo de diez minutos | [PowerPoint](docs/entrega/presentacion-candidata.pptx) · [PDF](docs/entrega/presentacion-candidata.pdf) · [Guion](docs/entrega/GUION-DEMO.md); demo en diapositivas 6–7. |

Algunos nombres de archivo conservan el identificador histórico `candidata` para no romper enlaces; sus documentos se actualizaron con la ampliación y su estado de publicación. Tener las diapositivas o el acta preparada no demuestra un ensayo realizado o una aceptación firmada.

Referencias adicionales: [REQ-01 y modelo de datos](docs/evidencias-iso29110/REQ-01-requisitos-y-modelo-datos.md), [matriz RF/RNF y M1–M7](docs/entrega/MATRIZ-TRAZABILIDAD-FINAL.md), [seguimiento de integración](docs/evidencias-iso29110/AV-02-integracion-final.md) y [contratos OpenAPI](docs/api/README.md).

## Estructura del repositorio

```text
backend/     API, seguridad, reglas de negocio, migraciones y pruebas Java
frontend/    SPA React/TypeScript y pruebas de interfaz
content/     Documentación de procedencia del contenido académico
database/    Diseño y documentación de base de datos
deploy/      Compose, Nginx y ejemplo de variables de entorno
docs/        Requisitos, arquitectura, manuales, informe y entrega
scripts/     Validación de contratos y fuentes
tests/       Harness HTTP/Chromium y regresiones documentales
```

Spec Kit y el material personal de preparación se mantienen en el espacio académico exterior; no son dependencias necesarias para arrancar esta aplicación.

## Equipo y contribuciones

| Integrante | Aportes principales |
|---|---|
| Erick Obando | Gestión e integración, métricas, tablero, exportación y consolidación de entrega. |
| Carlos Caiza | Fichas, organizaciones, historial, modelo de datos y manual técnico. |
| Sebastián Lasso | Evaluaciones, evidencias, acciones de mejora, pruebas y manual de usuario. |
| Jonathan Jaguaco | Biblioteca, administración, roles, auditoría y controles de integración. |

El historial y los PR conservan las autorías; la tabla resume aportes, no asigna todo un módulo en exclusiva. La declaración de asistencia de IA se documenta en el [informe técnico](docs/informe-tecnico/informe-integracion-candidato.md#9-declaración-de-uso-de-ia) sin atribuir modelos, prompts o archivos no declarados.

El flujo de trabajo utiliza `develop` para integración y `main` para publicación, con Conventional Commits, pruebas y revisión de otro integrante. Ver [CONTRIBUTING.md](CONTRIBUTING.md).

## Licencia y uso del contenido

El código del proyecto se distribuye bajo [licencia MIT](LICENSE). Esa licencia **no otorga derechos sobre las normas ISO/IEC enlazadas**: sus documentos mantienen sus condiciones de acceso y derechos de autor. No incorporar PDFs protegidos, credenciales, `.env`, tokens o datos personales reales al repositorio.
