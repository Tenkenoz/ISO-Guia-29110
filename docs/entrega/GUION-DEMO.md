# Guion por integrante y diapositiva

Base publicada:b00a7b6. Ampliación:9441b38, PR72 en revisión; confirmar su despliegue antes del recorrido ampliado. Demo6–7; cierre con logros y trabajos futuros. No se inventa ensayo ejecutado.

## 1. ISO-Guía 29110 — 20 s

### Erick · 20 s

Buenos días. Somos Erick, Carlos, Sebastián y Jonathan. ISO-Guía 29110 permite consultar normas y registrar una autoevaluación con evidencias, resultados y acciones de mejora. Mostraremos cómo funciona y cómo comprobamos su comportamiento.

Acciones:
- Mostrar la portada; no abrir todavía el navegador.

Pase:Continúa Jonathan.

## 2. Problema, usuarios y alcance — 40 s

### Jonathan · 40 s

El problema es organizar la información de las normas y relacionarla con una evaluación verificable. La aplicación permite consultar fichas, registrar respuestas, conservar evidencias y revisar resultados. Separamos tres roles: quien mantiene el contenido, quien evalúa y quien consulta. Tenemos catorce fichas y una carga ampliada de setenta y ocho ítems académicos, con fuente y estado de revisión. No equivale al texto íntegro de las normas.

Acciones:
- Señalar problema, usuarios y alcance; no prometer certificación ni listas completas.

Pase:Continúa Carlos.

## 3. Requisitos que se convierten en módulos — 40 s

### Carlos · 40 s

Tomamos los requisitos de la guía y los organizamos en módulos. Biblioteca, fichas y acceso oficial cubren la consulta. Las listas guardan respuestas y evidencias. El tablero calcula indicadores, muestra brechas e historial, y genera reportes. Administración mantiene contenido y usuarios. Además, verificamos permisos y persistencia. La ampliación cubre catorce partes con datos trazables. Se midió rendimiento local; la medición del laboratorio es una comprobación distinta.

Acciones:
- Mostrar las familias de requisitos, no leer los quince uno por uno.

Pase:Continúa Carlos.

## 4. Arquitectura y datos — 50 s

### Carlos · 50 s

El recorrido empieza en el navegador. React muestra la pantalla y envía una solicitud a la API. Spring Boot, con Java 21, comprueba la identidad, los permisos y las reglas antes de guardar. PostgreSQL conserva organizaciones, evaluaciones y respuestas; Flyway controla los cambios del esquema. V11 permite guardar los bytes en PostgreSQL para no perderlos con el disco efímero del hosting. La descarga sigue pasando por autorización del servidor. Por ejemplo, al marcar Parcial, la solicitud recorre estas capas y regresa con la respuesta guardada. Abajo vemos las relaciones: una organización tiene evaluaciones, y sus respuestas se vinculan con evidencias y acciones.

Acciones:
- Recorrer las flechas del diagrama: navegador, API y base de datos.
- Señalar la rama de archivos protegidos y explicar el ejemplo de guardar Parcial.
- Mostrar las relaciones de datos al pie; abrir arquitectura solo si preguntan.

Pase:Continúa Erick.

## 5. Plan de trabajo y responsabilidades — 35 s

### Erick · 35 s

Aquí vinculamos los roles con nuestros aportes. Yo, Erick, asumí gestión, liderazgo técnico y programación: GP, LT y PR. Carlos trabajó análisis, diseño y programación: AN, DIS y PR. Jonathan, diseño y programación: DIS y PR. Sebastián, programación y pruebas: PR. Los cuatro formamos el equipo de trabajo, ET. EDT-01 identifica al docente y al Grupo 1 como cliente académico, CL. El plan organiza tres sprints con revisión de cambios.

Acciones:
- Mostrar las siglas junto al nombre de cada integrante.
- Explicar la correspondencia entre roles y aportes documentados, sin presentarla como una designación formal adicional.
- Señalar ET para los cuatro y CL para el cliente académico indicado en EDT-01.
- Los roles del proyecto son distintos de Administrador, Evaluador y Consultor en la aplicación.

Pase:Desde aquí pasamos al navegador para demostrar el flujo.

## 6. Demostración: de la organización al resultado — 190 s

### Jonathan · 30 s

Buscamos la guía del Perfil Básico y abrimos su ficha. Aquí se consulta el propósito de la norma y su enlace oficial. La captura sirve como respaldo; durante la demostración recorreremos la aplicación. Las fichas no garantizan que todos los checklists estén completos.

### Carlos · 30 s

Seleccionamos la organización ficticia que usaremos en toda la demo. Registramos su tamaño y perfil objetivo. Iniciamos la evaluación de esta norma porque tiene trece ítems académicos de Tabla 7 disponibles en la ampliación probada. Si una norma no tiene ítems activos, el servidor rechaza el inicio de una evaluación.

### Sebastián · 75 s

Usamos trece respuestas:un Cumple, un Parcial, un No cumple y diez No aplica. Dejamos la lista preparada y guardamos un cambio en vivo. Cada respuesta queda asociada al usuario autenticado. En una respuesta guardada adjuntamos este archivo sintético y comprobamos que aparece. Para el ítem Parcial registramos el hallazgo y una acción de mejora con prioridad y estado. La evidencia respalda la valoración; la acción describe qué vamos a mejorar. Al finalizar, el sistema bloquea la edición. Los datos de este ejemplo son de ensayo y no acreditan cumplimiento normativo real.

### Erick · 25 s

El tablero calcula el porcentaje con los datos guardados. Cumple aporta uno, Parcial aporta medio y No aplica sale del denominador. Con diez No aplica quedan tres ítems aplicables y obtenemos cincuenta por ciento. Las respuestas Parcial y No cumple forman las brechas.

### Carlos · 30 s

Mostramos una evaluación cerrada que preparamos para el ensayo. El cierre conserva el resultado y los ítems que participaron. El historial permite consultar y comparar evaluaciones. Para corregir un cierre se requiere una reapertura autorizada con motivo, y el sistema registra esa operación.

Acciones:
- Antes de exponer, verificar que la instancia contiene la ampliación del PR72; no afirmar que Render ya la tiene mientras no se integre y redespliegue.
- Antes de empezar: iniciar sesión como evaluador y preparar la organización y los campos largos, sin declarar que la demo ya ocurrió.
- Jonathan abre Biblioteca y ficha; Carlos selecciona organización; Sebastián trabaja en la misma evaluación.
- Preparar trece respuestas:1 C,1 P,1 NC y10 NA; cargar un TXT o PDF sintético y guardar una acción en P.
- Erick abre Tablero y reportes, selecciona la misma organización y muestra 50 % y las brechas.
- Carlos muestra un cierre/historial preparado; no perder tiempo creando una segunda evaluación completa en vivo.

Pase:Seguimos en el navegador para exportar y mostrar administración.

## 7. Demostración: reportes, CRUD y permisos — 130 s

### Erick · 50 s

Exportamos la evaluación en PDF y Excel y abrimos ambos archivos. Comparamos la organización, el porcentaje, las respuestas, la evidencia y la descripción de la acción con el tablero. El servidor genera los documentos desde los datos persistidos. El evaluador exporta sus propias evaluaciones, el administrador tiene permisos más amplios y el consultor no puede exportar. Esta comprobación permite detectar diferencias entre lo que vemos en pantalla y lo que entregamos.

### Jonathan · 55 s

En otra sesión entramos como administrador. Creamos una cuenta temporal, consultamos su registro, editamos el nombre y la desactivamos. La baja conserva el historial. Este módulo también mantiene normas e ítems. El servidor verifica los permisos en cada operación; ocultar un botón no basta para proteger una función. Para la demo usamos una cuenta de prueba y conservamos activa la cuenta administradora.

### Jonathan · 25 s

Ahora mostramos el consultor: puede revisar biblioteca, tablero e historial, pero no responder, exportar ni administrar. Un estudiante que únicamente revisa puede usar este rol. Si necesita responder el checklist, debe tener una cuenta Evaluador. Regresamos a las diapositivas.

Acciones:
- Abrir PDF y XLSX, no limitarse a pulsar Descargar.
- Mantener perfiles de navegador separados para Evaluador, Administrador y Consultor; no compartir cookies entre pestañas del mismo perfil.
- Preparar formulario de cuenta ficticia antes del turno; introducir la clave fuera de la proyección.
- Mostrar creación, fila consultada, edición y desactivación del registro temporal, no de una cuenta real.
- Comprobar ausencia de controles del consultor; una prueba HTTP de 403 queda en evidencia de respaldo.

Pase:Volvemos a diapositivas: ahora mostramos las pruebas y evidencias.

## 8. Pruebas y defectos corregidos — 55 s

### Sebastián · 55 s

La ejecución registrada aprobó 125 pruebas backend, 140 frontend y 36 comprobaciones integradas. Explicamos dos defectos. Primero, Excel omitía la descripción de la acción: se incorporó el campo estructurado y la prueba abre el XLSX para comprobar el texto. Segundo, una respuesta excluida podía reaparecer en un informe tras reabrir y cerrar: guardamos los ítems que realmente participaron en el cierre. Las pruebas cubren la exclusión y una segunda desactivación. Tenemos los enlaces al informe y al CI, y una ficha con el antes, la corrección y la prueba. Esto no significa cobertura total; faltan validaciones externas.

Acciones:
- Mostrar las cifras registradas y los dos defectos resumidos en pantalla.
- Explicar antes, corrección y prueba de cada defecto.
- Si preguntan, abrir 06-dos-defectos-antes-correccion-prueba.html. Mantener los botones al informe y al CI, sin abrir todos los logs.

Pase:Sebastián conecta las pruebas con las evidencias GP/IS.

## 9. Perfil Básico aplicado al propio proyecto — 20 s

### Sebastián · 20 s

Aquí están las evidencias: el enunciado define el alcance; el plan reparte el trabajo; requisitos y arquitectura guían la construcción; IP-01 registra las pruebas. El acta de entrega organiza la documentación y cada archivo respalda una actividad del proyecto.

Acciones:
- Señalar los seis documentos y su contenido resumido visible en la diapositiva.
- Relacionar EDT y PP con gestión, y REQ, ARQ e IP con implementación.
- Aclarar que ACT-ACE está preparada, sin aceptación real. Abrir documentos solo para ampliar.

Pase:Erick presenta las conclusiones.

## 10. Cierre y trabajos futuros — 20 s

### Erick · 20 s

Cerramos mostrando una aplicación funcional para consultar normas, evaluar una organización, conservar evidencias y generar reportes. Como trabajos futuros proponemos ampliar los checklists normativos, agregar más organizaciones y métricas, y mejorar reportes y escalabilidad. Esta base queda preparada para seguir evolucionando. Gracias; ahora podemos responder sus preguntas.

Acciones:
- Mostrar el índice de entrega. Responder preguntas con los documentos enlazados y distinguir publicación técnica de aceptación académica.

Pase:Continúa la sesión de preguntas.
