# Manual de usuario — ISO-Guía 29110

**Versión:** borrador 0.1, Sprint 3  
**Audiencia:** evaluadores y consultores  
**Entorno:** aplicación web ISO-Guía 29110  
**Datos de demostración:** sintéticos y no normativos

> Este borrador explica el flujo que se probó en la rama de la Issue #16. Las capturas reales aún no se han incorporado al repositorio; el manual no las sustituye por maquetas. La cobertura completa de checklists está pendiente de una fuente aprobada.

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

**Recorrido directo desde la ficha (RNF-01):** si inició sesión como evaluador y ya existe una organización predeterminada, abra la ficha de la norma y presione **Iniciar evaluación**. El sistema crea la evaluación y abre el checklist con norma y organización seleccionadas. El siguiente clic sobre una respuesta registra el primer ítem. En la prueba manual de este checkout fueron dos clics desde la ficha hasta guardar una respuesta (uno para iniciar, uno para responder).

1. Abra **Listas de verificación**.
2. En **Nueva evaluación**, elija la organización y norma.
3. Presione **Iniciar evaluación**. El nuevo registro aparece en **Evaluaciones guardadas**.
4. Para continuar un registro previo, elija su botón en la lista.

El sistema guarda la evaluación y sus respuestas en el servidor. Al regresar a la pantalla puede volver a abrir un registro guardado.

## 5. Responder ítems

Para cada ítem, marque **Cumple**, **Parcial**, **No cumple** o **No aplica**. Escriba una observación si corresponde. Al guardar, la aplicación asocia la identidad autenticada como responsable y registra la fecha. Los valores son datos de evaluación del usuario; no constituyen una certificación.

En los datos de demo cada ítem se identifica visiblemente como **DEMO / NO NORMATIVO** y no se debe usar para evaluar conformidad.

## 6. Adjuntar evidencia

En la respuesta guardada, use **Adjuntar evidencia**. Escriba una descripción y, de ser necesario, una observación. Puede:

- **Registrar enlace:** use una URL HTTPS pública. No se aceptan direcciones locales ni enlaces con credenciales.
- **Cargar archivo:** los formatos permitidos en esta versión son PDF, PNG, JPEG, TXT y CSV, con un máximo de 10 MiB. La aplicación valida el tipo declarado y la firma del archivo.

Las evidencias existentes muestran descripción, observación, responsable y fecha. Puede actualizar los metadatos, abrir el enlace, descargar un archivo o eliminar la evidencia mientras la evaluación siga abierta y tenga permisos. El acceso a archivos se controla en el servidor.

## 7. Registrar una brecha y una acción de mejora

Las respuestas **Parcial** y **No cumple** muestran el formulario **Brecha y acción de mejora**. Complete hallazgo y acción, seleccione prioridad y estado, y si hace falta asigne un ID de usuario activo. Añada fecha objetivo u observaciones y presione **Guardar acción de mejora**. La acción queda vinculada a la respuesta; el sistema registra quién hizo el cambio y muestra el historial.

Consulte **Tablero y reportes** para ver la brecha y la acción en las salidas disponibles para su rol.

## 8. Guardar y finalizar

Las evaluaciones en curso se guardan al registrar respuestas y cambios. Puede volver a abrirlas desde la lista.

Para finalizar, responda todos los ítems y presione **Finalizar evaluación**. Una evaluación finalizada queda en modo de solo lectura. Si debe corregirse, use la operación de reapertura disponible en **Historial** e indique un motivo.

## 9. Privacidad y roles

Un evaluador administra sus evaluaciones; el administrador puede consultar y gestionar según los permisos de la aplicación. El consultor dispone de lectura donde está habilitada. La interfaz puede ocultar controles, pero la autorización efectiva se comprueba en el servidor.

No suba archivos ejecutables, secretos, certificados privados ni datos personales innecesarios. La ruta física de almacenamiento no se expone en la interfaz ni en las respuestas de la API.

## 10. Límite del checklist

El repositorio no contiene, y el responsable no dispone todavía, la fuente aprobada para completar las 14 partes de Tabla 6 ni el mínimo de otros ítems solicitado por Issue #16. Hasta contar con la referencia aprobada y validarla, ese contenido queda pendiente. Los fixtures que empiezan con `DEMO-` son sintéticos y no normativos.

## 11. Capturas y revisión editorial pendientes

Las capturas de navegador deben tomarse de una instalación y conjunto de datos autorizados, ocultando identificadores y datos personales. La captura observada durante la prueba de la rama no pudo guardarse como archivo con las herramientas de esta sesión; por esa razón este borrador PDF no incluye imágenes y no presenta imágenes inventadas. Añadir los PNG aprobados antes de declarar terminado el entregable documental.
