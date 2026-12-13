# Manual del administrador — ISO-Guía 29110

Versión 0.2 · Sprint 3 · Autor original: Jonathan Jaguaco; actualización de integración: Erick Obando

Base publicada: main b00a7b6/V11. Ampliación de checklists en PR #72, probada localmente: 78 ítems académicos para 14 partes. La importación no marca VALIDADO automáticamente y su reaplicación conserva las bajas y estados de revisión. Los fixtures DEMO quedan guardados pero inactivos; no se borran respuestas ni evidencias históricas.
Módulo M7 / RF-15 · Rama `feature/jonathan-s3-integral`

## 1. Propósito

Este manual describe cómo administrar usuarios, roles, familias, normas,
apartados e ítems desde la aplicación ISO-Guía 29110. La administración permite
incorporar otra familia normativa o nuevas partes **sin recompilar** la
aplicación: los cambios se guardan en PostgreSQL y el catálogo público los lee
en la siguiente consulta.

La administración no sustituye la autorización del servidor. Aunque un botón no
se muestre en la interfaz, toda llamada a `/api/v1/admin/**` se valida contra el
rol `ADMINISTRADOR`.

## 2. Requisitos y acceso

- Cuenta con rol `ADMINISTRADOR` y sesión activa.
- Contraseña inicial o restablecida de al menos 12 caracteres.
- En despliegue local, `AUTH_DEMO_ENABLED=true` y `AUTH_DEMO_PASSWORD` definidos
  en `deploy/.env` crean `admin@demo.local` sin credenciales fijas en Git.
- La pantalla está en **Administración** (`/administracion`) y solo aparece en
  la navegación del administrador.

Si un evaluador o consultor abre la ruta directamente, la interfaz lo redirige a
«Acceso denegado» y la API responde 403. Sin sesión responde 401.

## 3. Organización de la pantalla

La pantalla usa cinco pestañas:

| Pestaña | Uso |
|---|---|
| Usuarios y roles | Alta, edición, activación y desactivación de cuentas. |
| Familias | Agrupación superior del catálogo (por ejemplo, ISO/IEC 29110). |
| Normas | Ficha de cada parte: título, edición, tipo, enlace y fuente. |
| Apartados e ítems | Estructura del checklist de una norma. |
| Auditoría | Últimos cambios administrativos registrados. |

Las pestañas se pueden recorrer con `Tab`, `Shift+Tab`, flechas izquierda/derecha,
`Home` y `End`. Los mensajes de éxito se anuncian como estado y los errores como
alerta.

## 4. Usuarios y roles

### 4.1 Roles disponibles

| Rol | Lectura | Escritura funcional | Administración |
|---|---|---|---|
| `ADMINISTRADOR` | Todo | Organizaciones, evaluaciones y contenido | Sí |
| `EVALUADOR` | Catálogo, organizaciones, sus evaluaciones | Organizaciones y evaluaciones propias | No (403) |
| `CONSULTOR` | Catálogo, organizaciones, métricas e historial | No | No (403) |

### 4.2 Crear un usuario

1. Abre **Administración → Usuarios y roles**.
2. Completa **Nombre completo**, **Correo**, **Rol asignado** y **Contraseña
   inicial**.
3. Pulsa **Crear usuario**.
4. Verifica el mensaje de confirmación y que la fila aparezca en la tabla.

Reglas:

- El correo se normaliza a minúsculas para evitar duplicados por mayúsculas.
- La contraseña se cifra con BCrypt en el servidor; la API nunca devuelve el
  hash ni la contraseña.
- La contraseña debe tener al menos 12 caracteres y no superar 72 bytes UTF-8.
- Un correo repetido responde 409 con un mensaje sin detalles SQL.

### 4.3 Editar o restablecer contraseña

1. Pulsa **Editar** en la fila del usuario.
2. Cambia nombre, correo, rol o estado.
3. Para restablecer la contraseña, escribe una nueva en **Nueva contraseña
   (opcional)**. Si la dejas vacía, la contraseña actual se conserva.
4. Pulsa **Guardar cambios**.

### 4.4 Desactivar y reactivar

- **Desactivar** impide iniciar sesión y revoca el efecto de la cuenta en la
  siguiente petición (el filtro JWT recarga el usuario activo).
- **Reactivar** vuelve a habilitar la cuenta. El historial se conserva.
- El servidor impide que un administrador se desactive a sí mismo o se quite su
  propio rol.
- También impide degradar o desactivar al último administrador activo. Si
  necesitas cambiar de administrador, crea o reactiva otro primero.

## 5. Familias

Una familia agrupa normas en la biblioteca y el mapa.

1. Abre **Familias**.
2. Completa **Código**, **Nombre**, **Descripción** y **Orden**.
3. Pulsa **Crear familia**.

- El código debe ser único.
- El orden controla la posición de la familia en los listados.
- **Eliminar** solo procede si la familia no contiene normas. Si contiene alguna,
  el servidor responde 409; primero reasigna o desactiva sus normas.

## 6. Normas

1. Abre **Normas**.
2. Pulsa **Crear norma** o **Editar** en una fila existente.
3. Completa los datos de la ficha:
   - Familia, código, título y edición.
   - Tipo de documento y tipo de acceso.
   - Enlace oficial HTTPS y cita de la fuente.
   - Estado de la fuente y fecha de verificación.
   - Audiencia, propósito, introducción y contenido resumido.
   - Orden y estado activo.
4. Pulsa **Crear norma** o **Guardar cambios**.

Reglas:

- El enlace oficial debe iniciar con `https://`.
- Si el estado es `VERIFICADO` o `NO_DISPONIBLE`, la fecha de verificación es
  obligatoria.
- El código de norma es único.
- **Desactivar** es una baja lógica: la norma deja de aparecer en el catálogo
  público, pero sus evaluaciones, respuestas y evidencias se conservan.
- Para reactivar, edita la norma y marca **Norma activa**.

Usa paráfrasis propia y fuentes oficiales. No copies documentos ISO protegidos
ni inventes datos de normalización.

## 7. Apartados e ítems

1. Abre **Apartados e ítems**.
2. Selecciona una norma en **Norma**.
3. Crea o edita un apartado con **Código**, **Nombre**, **Descripción**, **Orden**
   y **Apartado activo**.
4. En la tabla de apartados, pulsa el código del apartado para seleccionarlo.
5. Crea o edita sus ítems con **Código**, **Enunciado**, **Evidencia esperada**,
   **Rol responsable**, **Orden** y **Ítem activo**.
6. En **Trazabilidad y fuente (opcional)** puedes registrar proceso, actividad,
   tarea, documento, referencia, URL y estado de validación.

Reglas:

- El código y el orden son únicos dentro del apartado; el código y el orden de
  apartado son únicos dentro de la norma.
- Los estados de validación son `PENDIENTE_VALIDACION`, `VALIDADO` y
  `DEMO_NO_NORMATIVO`.
- La baja es lógica. Un ítem desactivado desaparece del checklist público, pero
  las respuestas históricas permanecen.

## 8. Auditoría

La pestaña **Auditoría** muestra los últimos eventos con:

- Fecha y hora visibles en hora de Ecuador.
- Actor (nombre del usuario administrador).
- Acción: `CREAR`, `ACTUALIZAR`, `DESACTIVAR` o `ELIMINAR`.
- Recurso e identificador.
- Resumen legible del cambio.

La bitácora no contiene contraseñas, tokens ni el valor completo de los campos.
Se conserva aunque el usuario sea desactivado.

## 9. Verificación técnica

Desde la raíz del repositorio:

```bash
# Contratos OpenAPI
python3 scripts/validar-contrato.py

# Pruebas backend (incluye CRUD, RBAC, hash, auditoría y migraciones)
cd backend && ./mvnw -B verify

# Pruebas y build frontend
cd ../frontend && npm test && npm run lint && npm run build

# Despliegue real: salud, SPA, login y RBAC
cd .. && ./deploy/verificar-despliegue.sh
```

La prueba de integración `AdminApiIntegrationTest` verifica que el catálogo
público ve el contenido creado, que evaluador/consultor reciben 403, que la
contraseña queda cifrada y que la auto-baja se rechaza.

## 10. Problemas frecuentes

| Mensaje / síntoma | Causa probable | Acción |
|---|---|---|
| 403 en Administración | La cuenta no es `ADMINISTRADOR` o fue degradada. | Revisa el rol con otro administrador. |
| 401 | Sesión expirada o cookie de refresh ausente. | Vuelve a iniciar sesión. |
| 409 al crear | Código, correo u orden duplicado; familia con normas. | Corrige el valor o reasigna las normas. |
| 400 en norma | Enlace sin HTTPS o fecha de verificación ausente. | Completa los campos indicados. |
| No puedo desactivar mi cuenta | Protección del último administrador. | Crea o reactiva otro administrador. |
| El catálogo no muestra el cambio | Norma, apartado o ítem inactivo. | Edita y marca el estado activo. |

## 11. Límites y trazabilidad

- La administración cubre RF-15/M7 y la auditoría básica. No implementa firma
  electrónica ni flujos de aprobación de contenido.
- El contenido normativo completo de las 14 partes y los cinco ítems por norma
  restante depende de una fuente aprobada; no se inventa en este manual.
- La revisión de pares, el PR y el merge a `develop` son el gate J. Este manual
  no declara aceptación docente ni certificación ISO.
- Evidencia de ejecución: `docs/testing/JONATHAN-S3-ENTREGA.md` y
  `docs/testing/evidence/s3-jonathan/`.
