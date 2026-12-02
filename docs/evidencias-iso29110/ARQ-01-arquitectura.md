# ARQ-01 Arquitectura inicial — ISO-Guía 29110

| Campo | Detalle |
|---|---|
| Producto | ARQ-01 Diseño |
| Proyecto | ISO-Guía 29110 (Grupo 1) |
| Autor | Jonathan Jaguaco |
| Revisor técnico | Carlos Caiza |
| Aprobación | Erick Obando |
| Sprint | 1 — Inicio y base del proyecto |
| Rama | `docs/jonathan-arquitectura-base` |
| Fecha | 29 de noviembre de 2026 |
| Estado | Línea base integrada; revisión técnica aprobada en PR #32; quedan pendientes decisiones funcionales de permisos por rol. |

## Contenido

1. [Contexto del sistema](#1-contexto-del-sistema)
2. [Arquitectura por capas](#2-arquitectura-por-capas)
3. [Módulos de frontend y backend](#3-módulos-de-frontend-y-backend)
4. [Seguridad](#4-seguridad)
5. [Decisiones de tecnología](#5-decisiones-de-tecnología)
6. [Pendientes de revisión y aprobación](#6-pendientes-de-revisión-y-aprobación)

Los diagramas están en la carpeta [`diagramas/`](diagramas/). Cada uno se muestra como imagen y, debajo, se conserva su código fuente en Mermaid para poder editarlo.

---

## 1. Contexto del sistema

El diagrama de contexto muestra a ISO-Guía 29110 como una aplicación web única, sin detallar su estructura interna, junto con los actores que interactúan con ella y los datos que intercambian.

### 1.1 Actores

| Actor | Tipo | Interacción |
|---|---|---|
| Administrador | Persona | Gestiona normas, ítems y usuarios |
| Evaluador | Persona | Registra organizaciones, responde las listas de verificación, adjunta evidencias y obtiene reportes |
| Consultor | Persona | Consulta fichas y resultados sin modificar contenido |
| Fuentes oficiales de la norma | Sistema externo | Recibe al usuario cuando este abre el enlace a una norma |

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

### 1.3 Flujos de información

- **Usuarios → sistema:** credenciales, contenido de las normas, respuestas y evidencias.
- **Sistema → usuarios:** fichas, porcentaje de cumplimiento, brechas y reportes.
- **Sistema → fuentes oficiales:** enlace a la norma. El flujo es unidireccional: el sistema no descarga ni almacena documentos oficiales, por respeto a los derechos de autor de ISO e IEC.

### 1.4 Alcance

Quedan fuera de este diagrama la base de datos y los módulos internos, que se detallan en las secciones siguientes.

---

## 2. Arquitectura por capas

El sistema se organiza en cuatro capas. Cada capa solo usa a la que tiene debajo, y la presentación nunca accede directamente a la base de datos.

### 2.1 Responsabilidades

| Capa | Responsabilidad | Regla |
|---|---|---|
| Presentación | Vistas, navegación, formularios, gráficos y accesibilidad | No contiene reglas de cálculo ni acceso directo a la base |
| Lógica de negocio | Autenticación, evaluaciones, fórmula, estados, brechas y reportes | Validación obligatoria en el servidor |
| Datos | Entidades, relaciones, migraciones, semillas y consultas | Contenido configurable, sin codificar normas en componentes |
| Contenido | Normas y checklists en JSON/YAML o tablas | Permite agregar otras familias sin recompilar |

### 2.2 Diagrama

![Diagrama de capas de ISO-Guía 29110](diagramas/diagrama-capas.png)

<details>
<summary>Ver código fuente (Mermaid)</summary>

```text
flowchart TB
  subgraph FE["FRONTEND"]
    PRE["<b>Presentación</b><br/>Vistas, formularios, gráficos"]
  end

  subgraph BE["BACKEND"]
    LOG["<b>Lógica de negocio</b><br/>Login, fórmula, estados, reportes"]
  end

  subgraph ST["ALMACENAMIENTO"]
    DAT[("<b>Datos</b><br/>Entidades, migraciones, consultas")]
    CON["<b>Contenido</b><br/>Normas y checklists en JSON/YAML"]
  end

  PRE ==>|"consume la API"| LOG
  LOG ==>|"consulta"| DAT
  LOG ==>|"lee"| CON

  classDef presentacion fill:#0F6E56,stroke:#085041,color:#ffffff,stroke-width:2px
  classDef logica fill:#534AB7,stroke:#3C3489,color:#ffffff,stroke-width:2px
  classDef datos fill:#BA7517,stroke:#854F0B,color:#ffffff,stroke-width:2px
  classDef contenido fill:#5F5E5A,stroke:#2C2C2A,color:#ffffff,stroke-width:2px

  class PRE presentacion
  class LOG logica
  class DAT datos
  class CON contenido

  style FE fill:#E1F5EE,stroke:#0F6E56,stroke-dasharray:6 4,color:#04342C
  style BE fill:#EEEDFE,stroke:#534AB7,stroke-dasharray:6 4,color:#26215C
  style ST fill:#FAEEDA,stroke:#BA7517,stroke-dasharray:6 4,color:#412402

  linkStyle default stroke:#534AB7,stroke-width:2px
```

</details>

---

## 3. Módulos de frontend y backend

La fórmula de cumplimiento vive solo en el backend, en el servicio de cálculo, para probarla con pruebas unitarias y no duplicarla en las pantallas.

### 3.1 Módulos

| Módulo | Frontend (qué ve el usuario) | Backend (qué procesa) |
|---|---|---|
| M1 Biblioteca | Índice, buscador, mapa de la familia, navegación | Servicio de normas: listado por tipo y búsqueda |
| M2 Fichas | Vista de ficha con propósito, audiencia y relaciones | Servicio de normas: detalle de cada parte |
| M3 Acceso oficial | Botón de consulta y etiqueta de acceso | Entrega la URL y el tipo de acceso |
| M4 Lista de verificación | Formulario Cumple / Parcial / No cumple / No aplica, con evidencias | Servicio de evaluaciones: guarda respuestas y evidencias |
| M5 Tablero | Gráficos, porcentaje, estado y brechas | Servicio de cálculo: fórmula, estados y brechas |
| M6 Reportes | Botón de exportar PDF o Excel | Servicio de reportes |
| M7 Administración | Gestión de usuarios, normas e ítems | Servicio de administración con permisos por rol |
| Transversal | Login y rutas protegidas | Autenticación y autorización por rol |

### 3.2 Diagrama

![Diagrama de módulos de frontend y backend](diagramas/diagrama-modulos.png)

<details>
<summary>Ver código fuente (Mermaid)</summary>

```text
flowchart LR
  subgraph FE["FRONTEND"]
    direction TB
    F1["<b>Biblioteca y fichas</b><br/>M1, M2, M3"]
    F2["<b>Lista de verificación</b><br/>M4"]
    F3["<b>Tablero y reportes</b><br/>M5, M6"]
    F4["<b>Administración</b><br/>M7"]
    F5["<b>Login y rutas protegidas</b>"]
  end

  subgraph BE["BACKEND (API REST)"]
    direction TB
    B1["<b>Servicio de normas</b>"]
    B2["<b>Servicio de evaluaciones</b>"]
    B3["<b>Servicio de cálculo</b><br/>fórmula y estados"]
    B4["<b>Servicio de reportes</b>"]
    B5["<b>Servicio de administración</b>"]
    B6["<b>Autenticación y roles</b>"]
  end

  F1 --> B1
  F2 --> B2
  F3 --> B3
  F3 --> B4
  F4 --> B5
  F5 --> B6
  B2 --> B3

  classDef fe fill:#0F6E56,stroke:#085041,color:#ffffff,stroke-width:2px
  classDef be fill:#534AB7,stroke:#3C3489,color:#ffffff,stroke-width:2px
  class F1,F2,F3,F4,F5 fe
  class B1,B2,B3,B4,B5,B6 be

  style FE fill:#E1F5EE,stroke:#0F6E56,stroke-dasharray:6 4,color:#04342C
  style BE fill:#EEEDFE,stroke:#534AB7,stroke-dasharray:6 4,color:#26215C
  linkStyle default stroke:#534AB7,stroke-width:2px
```

</details>

---

## 4. Seguridad

La seguridad se aplica en la capa de lógica de negocio (backend). La capa de presentación oculta opciones según el rol, pero no es la que decide: toda acción se valida en el servidor.

### 4.1 Medidas

| Medida | Cómo se aplica | Requisito |
|---|---|---|
| Autenticación | Inicio de sesión con usuario y contraseña; el sistema entrega una sesión o token | RNF-03 |
| Contraseñas | Se almacenan como hash, nunca en texto plano | RNF-03 |
| Autorización | Cada petición se valida contra el rol del usuario | RNF-03 |
| Validación | Los datos recibidos se validan en el servidor antes de procesarse | RF-07 |
| Secretos | Contraseñas y archivos `.env` no se suben al repositorio | Plan del equipo |
| Evidencias | Se admiten archivos o enlaces; se valida el tipo y el tamaño | RF-08 |

### 4.2 Permisos por rol

| Acción | Administrador | Evaluador | Consultor |
|---|---|---|---|
| Consultar biblioteca y fichas | Sí | Sí | Sí |
| Responder listas de verificación | No | Sí | No |
| Ver tablero y reportes | Sí | Sí | Sí |
| Gestionar normas, ítems y usuarios | Sí | No | No |

> Los permisos son una propuesta inicial y se confirman con el equipo (ver sección 6).

---

## 5. Decisiones de tecnología

La pila base fue confirmada por el equipo al cierre del Sprint 1 (issue [#36](https://github.com/Tenkenoz/ISO-Guia-29110/issues/36), 2 de diciembre de 2026): **React + Spring Boot + PostgreSQL + JWT + Docker Compose**. Las filas de documentación de API e integración continua conservan su estado de propuesta. La justificación original se mantiene para trazabilidad y la guía exige justificarla en el informe técnico.

### 5.1 Decisiones

| Componente | Opción | Alternativas | Justificación | Estado |
|---|---|---|---|---|
| Frontend | React | Vue, Angular, Blazor | Interfaz por componentes; permite reutilizar vistas y aplicar accesibilidad (RNF-07) | Confirmada (Sprint 1, #36) |
| Backend | Spring Boot | Node.js/Express, FastAPI, Django, ASP.NET | API REST que concentra la lógica y la fórmula de cumplimiento | Confirmada (Sprint 1, #36) |
| Base de datos | PostgreSQL | SQLite, MySQL | Modelo relacional con integridad entre normas, ítems y evaluaciones; persistencia (RNF-02) | Confirmada (Sprint 1, #36) |
| Autenticación | JWT | Sesiones en servidor | Permite validar el rol en cada petición (RNF-03) | Confirmada (Sprint 1, #36) |
| Documentación de la API | Swagger/OpenAPI | Postman | Documenta y permite probar los endpoints | Propuesta |
| Instalación | Docker Compose | Instalación manual | Instalación reproducible en otro equipo (RNF-06) | Confirmada (Sprint 1, #36) |
| Control de versiones | Git y GitHub | — | Historial de commits por integrante y revisión por pull request | Definido |
| Integración continua | GitHub Actions | — | Ejecuta lint y pruebas en cada pull request | Propuesta del Plan |

### 5.2 Criterios de elección

- Que el equipo conozca la tecnología o pueda aprenderla en el plazo.
- Que permita pruebas automatizadas del cálculo de cumplimiento.
- Que se instale y ejecute en otro equipo siguiendo el manual técnico.

---

## 6. Pendientes de revisión y aprobación

- [x] Pila base confirmada: React, Spring Boot, PostgreSQL, JWT y Docker Compose (Sprint 1, #36).
- [ ] Confirmar la tabla de permisos por rol (sección 4.2).
- [ ] Revisión técnica de Carlos Caiza.
- [ ] Aprobación de Erick Obando.
