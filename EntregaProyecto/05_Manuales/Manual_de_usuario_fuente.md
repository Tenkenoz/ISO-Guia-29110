# Manual de usuario — ISO-Guía 29110

**Versión:** 0.3, ampliación académica de checklists (13/12/2026)
**Audiencia:** evaluadores y consultores  
**Entorno:** aplicación web ISO-Guía 29110  
**Datos de demostración:** sintéticos y no normativos

> Base publicada: main `b00a7b6` con V11. Este manual describe la ampliación de 78 ítems académicos probada en `9441b38`, PR #72 en revisión. Las capturas y reportes son ejecuciones locales con respuestas sintéticas; no afirman que esa ampliación ya esté desplegada ni aceptada por el docente.

## 1. Acceso

Abra la dirección de la aplicación que le entregue su administrador. Ingrese el correo y contraseña asignados y elija **Ingresar**. No comparta su sesión ni utilice credenciales de demostración en producción. El acceso de demostración está deshabilitado por defecto y solo existe cuando un administrador lo habilita con una contraseña temporal fuera del repositorio.

Al iniciar sesión verá los módulos disponibles para su rol. Use **Cerrar sesión** cuando termine en un equipo compartido.

## 2. Registrar una organización

1. Abra **Organizaciones**.
2. En **Nueva organización**, escriba un nombre y el tamaño del equipo.
3. Elija el perfil objetivo y presione **Crear organización**.
4. Verifique el mensaje de confirmación y la fila nueva en el directorio.

Use datos de organizaciones autorizadas. Para entrenamiento utilice nombres sintéticos, no empresas reales.

## 3. Consultar normas

Abra **Biblioteca** y busque la norma por código o título. La ficha muestra la información disponible y enlaces de referencia. La existencia de una ficha no significa que el checklist de la norma esté completo o que se haya verificado una fuente oficial.

## 4. Crear o abrir una evaluación

**Recorrido directo desde la ficha (RNF-01):** si inició sesión como evaluador y ya existe una organización predeterminada, abra la ficha de la norma y presione **Iniciar evaluación**. El sistema reutiliza una evaluación en progreso de la misma organización y norma, si existe; en otro caso crea una y abre el checklist con norma y organización seleccionadas. El siguiente clic sobre una respuesta registra el primer ítem. En la regresión automatizada real de 13/12/2026 se midieron dos clics desde la ficha hasta guardar una respuesta por HTTP (uno para iniciar, uno para responder). Se parte de sesión y organización existentes; no incluye el registro de estas.

1. Abra **Listas de verificación**.
2. En **Nueva evaluación**, elija la organización y norma.
3. Presione **Iniciar evaluación**. El nuevo registro aparece en **Evaluaciones guardadas**.
4. Para continuar un registro previo, elija su botón en la lista.

El sistema guarda la evaluación y sus respuestas en el servidor. Al regresar a la pantalla puede volver a abrir un registro guardado.

![Figura 1. Ficha real de la norma con acceso al flujo de evaluación; entorno local y datos sintéticos.](capturas/ficha.png)

## 5. Responder ítems

Para cada ítem, marque **Cumple**, **Parcial**, **No cumple** o **No aplica**. Escriba una observación si corresponde. Al guardar, la aplicación asocia la identidad autenticada como responsable y registra la fecha. Los valores son datos de evaluación del usuario; no constituyen una certificación.

El conjunto ampliado tiene trece ítems del ejemplo obligatorio del Perfil Básico y cinco por cada otra parte: 78 en total. La carga conserva fuentes y muestra el estado de revisión del contenido; no es una certificación ni una validación normativa independiente. Los cuatro fixtures demo anteriores permanecen inactivos y no se mezclan con las nuevas evaluaciones.

![Figura 2. Controles reales de respuesta y observación; ítem académico trazable con estado de revisión visible.](capturas/responder-item.png)

## 6. Adjuntar evidencia

En la respuesta guardada, use **Adjuntar evidencia**. Escriba una descripción y, de ser necesario, una observación. Puede:

- **Registrar enlace:** use una URL HTTPS pública. No se aceptan direcciones locales ni enlaces con credenciales.
- **Cargar archivo:** los formatos permitidos en esta versión son PDF, PNG, JPEG, TXT y CSV, con un máximo de 10 MiB. La aplicación valida el tipo declarado y la firma del archivo.

Las evidencias existentes muestran descripción, observación, responsable y fecha. Puede actualizar los metadatos, abrir el enlace, descargar un archivo o eliminar la evidencia mientras la evaluación siga abierta y tenga permisos. El acceso a archivos se controla en el servidor. El borrado solicita confirmación y no se ejecuta si la cancela. Editar los metadatos conserva a quien aportó originalmente la evidencia.

## 7. Registrar una brecha y una acción de mejora

Las respuestas **Parcial** y **No cumple** muestran el formulario **Brecha y acción de mejora**. Complete hallazgo y acción, seleccione prioridad y estado, y si hace falta asigne un ID de usuario activo. Añada fecha objetivo u observaciones y presione **Guardar acción de mejora**. La acción queda vinculada a la respuesta; el sistema registra quién hizo el cambio y muestra el historial.

Si cambia una respuesta P/NC a C/NA, una acción ya existente conserva su lectura y su historial; no se puede modificar mientras no vuelva a ser P/NC. Los errores de permisos, servidor o red al cargar una acción se muestran como alerta, no se presentan como ausencia de información.

Consulte **Tablero y reportes** para ver la brecha y la acción en las salidas disponibles para su rol.

![Figura 3. Evidencias reales y acción de mejora recuperadas del servidor, con historial y datos sintéticos.](capturas/evidencia-accion.png)

## 8. Guardar y finalizar

Las evaluaciones en curso se guardan al registrar respuestas y cambios. Puede volver a abrirlas desde la lista.

Para finalizar, responda todos los ítems y presione **Finalizar evaluación**. Una evaluación finalizada queda en modo de solo lectura. Si debe corregirse, use la operación de reapertura disponible en **Historial** e indique un motivo.

## 9. Privacidad y roles

Un evaluador administra sus evaluaciones; el administrador puede consultar y gestionar según los permisos de la aplicación. El consultor dispone de lectura donde está habilitada. La interfaz puede ocultar controles, pero la autorización efectiva se comprueba en el servidor.

No suba archivos ejecutables, secretos, certificados privados ni datos personales innecesarios. La ruta física de almacenamiento no se expone en la interfaz ni en las respuestas de la API.

## 10. Inventario y procedencia del checklist

La carga ampliada ofrece una lista por cada una de las catorce partes: trece filas de Tabla 7 para 29110-5-1-2 y cinco controles de preparación por cada otra parte. Se deriva de la guía docente y referencias públicas; no equivale a todas las tareas del texto íntegro ISO. La carga inicial no se autoetiqueta VALIDADO: la revisión suficiente se registra después en administración. Para operar esta versión, confirmar que se desplegó el PR #72; la existencia de este manual no sustituye esa comprobación.

## 11. Tablero, exportaciones e historial

Abra **Tablero y reportes**, seleccione organización y norma y use **Ver desglose** para revisar conteos y brechas. C/P/NC/NA se calculan en el servidor. Todos NA muestra un resultado sin porcentaje; no significa 0 % de conformidad. Administrador y evaluador pueden descargar PDF y XLSX según permisos; consultor no puede exportar. El XLSX de esta candidata conserva la descripción de la acción estructurada.

![Figura 4. Tablero real con organización sintética, métricas y acceso al desglose.](capturas/tablero.png)

En **Historial** consulte los registros autorizados de la organización/norma. Para corregir una evaluación finalizada, indique un motivo de reapertura y vuelva a finalizarla después de actualizarla. La candidata guarda los ítems exactos que integran cada nuevo cierre: desactivarlos posteriormente no añade respuestas antiguas al resultado. Los registros anteriores a V10 con respuestas sobrantes no tienen membresía histórica inferible; requieren revisión explícita y no se corrigen inventando datos.

## 12. Evidencia y validación pendiente

Las figuras proceden de Chromium del 13/12/2026 sobre el conjunto académico y respuestas sintéticas; originales y resultados en `docs/testing/evidence/s3-checklists/`. Se ejecutaron 36 comprobaciones integradas con PostgreSQL real y evidencias en modo database de V11, además de 220 muestras de rendimiento local. Las imágenes no son prueba de validación humana ni de rendimiento de laboratorio.

La ejecución del procedimiento por otra persona y la aceptación académica siguen pendientes. No se inventan ejecutores, firmas ni resultados del laboratorio externo.
