# Capa de datos

El esquema se versiona con **Flyway** en `backend/src/main/resources/db/migration` y se aplica al
arrancar el backend o al ejecutar las pruebas de migración. Este directorio conserva la
documentación de la capa de datos y no contiene scripts ejecutables, para evitar dos fuentes de
verdad.

- Migraciones versionadas: `backend/src/main/resources/db/migration/V*.sql`.
- Datos iniciales del catálogo y de las listas: migraciones repetibles `R__` en las issues #11 y #20.
- Diccionario físico y reglas de borrado: `docs/evidencias-iso29110/DIS-01-modelo-fisico.md`.
- Modelo lógico y requisitos: `docs/evidencias-iso29110/REQ-01-requisitos-y-modelo-datos.md`.

No se ejecuta DDL manual ni se crean tablas desde la aplicación; los cambios de esquema se publican
como una nueva migración `V<n>`. Las entidades JPA deben mapear el esquema con
`spring.jpa.hibernate.ddl-auto=validate`.
