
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
