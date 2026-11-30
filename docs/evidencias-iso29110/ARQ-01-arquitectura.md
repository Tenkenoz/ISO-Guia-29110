# Diagrama de Capas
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

  linkStyle default stroke:#534AB7,stroke-width:2px capas
  
  
  
# Diagrama de módulos de Backend y Frontend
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

  cat >> docs/evidencias-iso29110/ARQ-01-arquitectura.md << 'EOF'

## Seguridad

La seguridad se aplica en la capa de lógica de negocio (backend). La capa de presentación oculta opciones según el rol, pero no es la que decide: toda acción se valida en el servidor.

### Medidas

| Medida | Cómo se aplica | Requisito |
|---|---|---|
| Autenticación | Inicio de sesión con usuario y contraseña; el sistema entrega una sesión o token | RNF-03 |
| Contraseñas | Se almacenan como hash, nunca en texto plano | RNF-03 |
| Autorización | Cada petición se valida contra el rol del usuario | RNF-03 |
| Validación | Los datos recibidos se validan en el servidor antes de procesarse | RF-07 |
| Secretos | Contraseñas y archivos .env no se suben al repositorio | Plan del equipo |
| Evidencias | Se admiten archivos o enlaces; se valida el tipo y el tamaño | RF-08 |

### Permisos por rol

| Acción | Administrador | Evaluador | Consultor |
|---|---|---|---|
| Consultar biblioteca y fichas | Sí | Sí | Sí |
| Responder listas de verificación | No | Sí | No |
| Ver tablero y reportes | Sí | Sí | Sí |
| Gestionar normas, ítems y usuarios | Sí | No | No |
EOF
