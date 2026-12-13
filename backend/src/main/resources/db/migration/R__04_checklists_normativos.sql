-- Checklists académicos trazables para las 14 partes de la Tabla 6.
-- Derivados de la guía docente y de fichas públicas; no sustituyen las normas completas.
-- La carga no acredita una validación normativa independiente.
--
-- El texto de los ítems es paráfrasis propia: no reproduce documentos ISO.
-- Esta carga cubre una lista por parte y las trece filas del ejemplo obligatorio del
-- Perfil Básico (todas las filas GP.1--GP.4 e IS.1--IS.6 de la Tabla 7) y al menos cinco para cada otra
-- parte. Cada fila conserva la ficha oficial y la referencia de la guía para
-- que el docente pueda revisar el origen y la evidencia esperada.

-- Las secciones son idempotentes para no perder respuestas/evaluaciones.
INSERT INTO apartado (norma_id, codigo, nombre, descripcion, orden, activo)
SELECT n.id, s.codigo, s.nombre, s.descripcion, s.orden, TRUE
FROM norma n
JOIN (VALUES
    ('29110-1-1','NORM-01','Ficha normativa — visión general','Contexto VSE, perfiles y documentos aplicables',10),
    ('29110-1-2','NORM-01','Ficha normativa — vocabulario','Terminología común de la familia',10),
    ('29110-2-1','NORM-01','Ficha normativa — marco y taxonomía','Reglas para seleccionar y estructurar perfiles',10),
    ('29110-3-1','NORM-01','Ficha normativa — evaluación','Preparación, evidencia y hallazgos de evaluación',10),
    ('29110-3-2','NORM-01','Ficha normativa — certificación','Expediente y organismo de certificación',10),
    ('29110-4-1','NORM-01','Ficha normativa — perfiles de software','Procesos, tareas y productos de los perfiles',10),
    ('29110-5-1-1','NORM-01','Ficha normativa — Perfil de Entrada','Aplicación del perfil inicial',10),
    ('29110-5-1-2','NORM-GP','Perfil Básico — gestión del proyecto','Tareas GP.1 a GP.4',10),
    ('29110-5-1-2','NORM-IS','Perfil Básico — implementación de software','Tareas IS.1 a IS.6',20),
    ('29110-5-1-3','NORM-01','Ficha normativa — Perfil Intermedio','Coordinación de varios proyectos',10),
    ('29110-5-1-4','NORM-01','Ficha normativa — Perfil Avanzado','Crecimiento y sostenibilidad de la VSE',10),
    ('29110-5-3','NORM-01','Ficha normativa — prestación de servicios','Gobierno, servicio, cliente e incidentes',10),
    ('29110-5-4','NORM-01','Ficha normativa — desarrollo ágil','Correspondencia entre prácticas ágiles y Perfil Básico',10),
    ('29110-5-6-1','NORM-01','Ficha normativa — sistemas, Entrada','Gestión y definición de sistemas en proyectos pequeños',10),
    ('29110-5-6-2','NORM-01','Ficha normativa — sistemas, Básico','Gestión y realización de sistemas',10)
) AS s(norma_codigo,codigo,nombre,descripcion,orden) ON s.norma_codigo=n.codigo
ON CONFLICT (norma_id, codigo) DO UPDATE SET
    nombre=EXCLUDED.nombre, descripcion=EXCLUDED.descripcion,
    orden=EXCLUDED.orden;

-- Perfil Básico: Tabla 7 de la guía de actividad (GP.1--GP.4 e IS.1--IS.6).
WITH datos(norma_codigo,apartado_codigo,codigo,enunciado,producto,rol,proceso,actividad,tarea,evidencia,referencia,orden) AS (VALUES
 ('29110-5-1-2','NORM-GP','GP.1-A','Se revisó el enunciado del trabajo y se acordaron las instrucciones de entrega con el cliente.','Enunciado revisado y plan del proyecto','GP, LT, CL','GP','Planificación','Acordar alcance y entregas','Enunciado revisado; plan del proyecto','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',1),
 ('29110-5-1-2','NORM-GP','GP.1-B','Existe un plan con tareas, estimaciones, calendario, recursos, riesgos y control de versiones.','Plan del proyecto aprobado','GP','GP','Planificación','Estimar y calendarizar','Plan aprobado; registro de riesgos; configuración del repositorio','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',2),
 ('29110-5-1-2','NORM-GP','GP.2-A','Se registran avances y actas de reunión con el cliente y el equipo.','Reportes de avance y actas','GP, ET','GP','Seguimiento','Comunicar el avance','Reportes fechados; actas','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',3),
 ('29110-5-1-2','NORM-GP','GP.2-B','El repositorio del proyecto cuenta con respaldo periódico y trazable.','Respaldo del repositorio','GP, LT','GP','Seguimiento','Controlar la configuración','Registro de respaldo; historial de cambios','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',4),
 ('29110-5-1-2','NORM-GP','GP.3-A','Se compara el avance real con el plan y se documentan acciones correctivas.','Acciones correctivas','GP','GP','Control','Comparar y corregir','Matriz plan-real; acciones con responsable y fecha','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',5),
 ('29110-5-1-2','NORM-GP','GP.3-B','Las solicitudes de cambio se evalúan y conservan su estado.','Solicitudes de cambio','GP, CL','GP','Control de cambios','Evaluar cambios','Solicitud; decisión; trazabilidad al requisito','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',6),
 ('29110-5-1-2','NORM-GP','GP.4','El cliente firma el acta de aceptación al cierre del proyecto.','Acta de aceptación','GP, CL','GP','Cierre','Aceptar la entrega','Acta firmada o aceptación registrada','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',7),
 ('29110-5-1-2','NORM-IS','IS.1','El equipo revisó el plan del proyecto al iniciar la implementación.','Acta de reunión','LT, ET','IS','Inicio de implementación','Revisar el plan','Acta de inicio; acuerdos técnicos','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',1),
 ('29110-5-1-2','NORM-IS','IS.2','La especificación de requisitos está verificada y validada por el cliente.','Especificación y resultado de validación','AN, CL','IS','Requisitos','Analizar y validar requisitos','Especificación versionada; resultado de validación','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',2),
 ('29110-5-1-2','NORM-IS','IS.3','La arquitectura y el diseño detallado son trazables a los requisitos.','Diseño y matriz de trazabilidad','DIS, LT','IS','Diseño','Diseñar la solución','Arquitectura; diseño detallado; matriz de trazabilidad','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',3),
 ('29110-5-1-2','NORM-IS','IS.4','Los componentes se construyeron con pruebas unitarias.','Componentes y resultados de pruebas','PR','IS','Construcción','Implementar y probar componentes','Código; casos y resultados unitarios','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',4),
 ('29110-5-1-2','NORM-IS','IS.5','Se ejecutaron pruebas de integración y se documentaron sus resultados.','Casos, procedimientos e informe de pruebas','PR, ET','IS','Integración','Integrar y verificar','Casos; resultados; defectos corregidos','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',5),
 ('29110-5-1-2','NORM-IS','IS.6','Se entregó la configuración del software con guía de usuario y documento de mantenimiento.','Configuración y guías','LT, GP','IS','Entrega','Transferir y mantener','Paquete de entrega; manual de usuario; mantenimiento','Guía ESPE1, Tabla 7; ISO/IEC TR 29110-5-1-2:2011',6)
)
INSERT INTO item_verificacion(apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo,proceso,actividad,tarea,evidencia_esperada,fuente_documental,referencia_documental,fuente_url,estado_validacion)
SELECT a.id,d.codigo,d.enunciado,d.producto,d.rol,d.orden,TRUE,d.proceso,d.actividad,d.tarea,d.evidencia,
       'Guía de actividad práctica ISO/IEC 29110 ESPE1; ficha oficial ISO/IEC 29110-5-1-2',d.referencia,n.enlace_oficial,'PENDIENTE_VALIDACION'
FROM datos d JOIN norma n ON n.codigo=d.norma_codigo JOIN apartado a ON a.norma_id=n.id AND a.codigo=d.apartado_codigo
ON CONFLICT (apartado_id,codigo) DO UPDATE SET
 enunciado=EXCLUDED.enunciado,producto_esperado=EXCLUDED.producto_esperado,rol_responsable=EXCLUDED.rol_responsable,
 orden=EXCLUDED.orden,proceso=EXCLUDED.proceso,actividad=EXCLUDED.actividad,tarea=EXCLUDED.tarea,
 evidencia_esperada=EXCLUDED.evidencia_esperada,fuente_documental=EXCLUDED.fuente_documental,
 referencia_documental=EXCLUDED.referencia_documental,fuente_url=EXCLUDED.fuente_url;

-- Las otras partes requieren como mínimo cinco verificaciones propias. Son
-- controles de preparación y conocimiento del documento, no una reproducción
-- de sus requisitos protegidos.
WITH datos(norma_codigo,codigo,enunciado,producto,rol,proceso,actividad,tarea,referencia,orden) AS (VALUES
 ('29110-1-1','V01','La organización confirmó que cumple el contexto de una VSE.','Perfil de organización y justificación','GP, CL','Contexto','Preparación','Confirmar características VSE','Guía ESPE1, §6 y ejemplo de Parte 1-1; ficha ISO 29110-1-1',1),
 ('29110-1-1','V02','Se identificó el perfil de ciclo de vida adecuado al contexto del proyecto.','Perfil seleccionado y justificación','GP, CL','Contexto','Selección de perfil','Seleccionar perfil','Guía ESPE1, §6; ficha ISO 29110-1-1',2),
 ('29110-1-1','V03','Se identificaron las partes de la familia aplicables al proyecto.','Mapa de aplicabilidad','GP, LT','Contexto','Aplicabilidad','Mapear documentos','Guía ESPE1, §6; ficha ISO 29110-1-1',3),
 ('29110-1-1','V04','El equipo conoce la relación entre perfiles, guías y especificaciones.','Mapa de relaciones explicado','ET','Contexto','Inducción','Explicar la familia','Guía ESPE1, §6; ficha ISO 29110-1-1',4),
 ('29110-1-1','V05','La edición consultada y su vigencia quedaron registradas.','Registro de edición y acceso','GP','Contexto','Control documental','Registrar fuente','Guía ESPE1, Tabla 6; ficha ISO 29110-1-1',5),
 ('29110-1-2','V01','El equipo identificó los términos de la familia usados en el proyecto.','Glosario del proyecto','ET','Terminología','Preparación','Identificar términos','Guía ESPE1, §6; ficha ISO 29110-1-2',1),
 ('29110-1-2','V02','El glosario distingue proceso, actividad, tarea y producto de trabajo.','Glosario revisado','AN, LT','Terminología','Análisis','Distinguir conceptos','Guía ESPE1, §6; ficha ISO 29110-1-2',2),
 ('29110-1-2','V03','Los nombres de roles usados por el equipo se relacionan con el vocabulario consultado.','Matriz de roles y términos','GP, LT','Terminología','Organización','Mapear roles','Guía ESPE1, §6; ficha ISO 29110-1-2',3),
 ('29110-1-2','V04','La ficha conserva la edición y la referencia de la fuente terminológica.','Ficha con cita','GP','Terminología','Control documental','Citar vocabulario','Guía ESPE1, Tabla 6; ficha ISO 29110-1-2',4),
 ('29110-1-2','V05','Las decisiones del proyecto usan el glosario común.','Acta o revisión con términos','ET','Terminología','Seguimiento','Aplicar glosario','Guía ESPE1, §6; ficha ISO 29110-1-2',5),
 ('29110-2-1','V01','Se documentó la regla usada para seleccionar un perfil.','Criterio de selección','GP, LT','Perfiles','Selección','Definir criterio','Guía ESPE1, §6; ficha ISO 29110-2-1',1),
 ('29110-2-1','V02','El perfil seleccionado se relacionó con procesos y productos esperados.','Matriz perfil-proceso-producto','LT, AN','Perfiles','Mapeo','Relacionar elementos','Guía ESPE1, §6; ficha ISO 29110-2-1',2),
 ('29110-2-1','V03','Las adaptaciones del perfil quedaron justificadas y aprobadas.','Registro de adaptación','GP, CL','Perfiles','Adaptación','Justificar adaptación','Guía ESPE1, §6; ficha ISO 29110-2-1',3),
 ('29110-2-1','V04','La selección mantiene coherencia entre audiencia, alcance y ciclo de vida.','Revisión de coherencia','LT','Perfiles','Revisión','Revisar coherencia','Guía ESPE1, §6; ficha ISO 29110-2-1',4),
 ('29110-2-1','V05','La ficha registra edición, fuente y decisión de aplicabilidad.','Ficha trazable','GP','Perfiles','Control documental','Registrar decisión','Guía ESPE1, Tabla 6; ficha ISO 29110-2-1',5),
 ('29110-3-1','V01','Se definieron alcance, perfil y objetivo de la evaluación.','Plan de evaluación','AN, GP','Evaluación','Preparación','Definir evaluación','Guía ESPE1, §6; ficha ISO 29110-3-1',1),
 ('29110-3-1','V02','Se identificaron las evidencias necesarias antes de evaluar.','Matriz de evidencias','AN, ET','Evaluación','Preparación','Planificar evidencia','Guía ESPE1, §6; ficha ISO 29110-3-1',2),
 ('29110-3-1','V03','Los hallazgos se registran con evidencia, responsable y fecha.','Registro de hallazgos','AN','Evaluación','Ejecución','Registrar hallazgos','Guía ESPE1, §6; ficha ISO 29110-3-1',3),
 ('29110-3-1','V04','El resultado distingue cumplimiento, brecha y aspecto no aplicable.','Informe de evaluación','AN, GP','Evaluación','Resultados','Clasificar resultados','Guía ESPE1, §6; ficha ISO 29110-3-1',4),
 ('29110-3-1','V05','El informe conserva el criterio y las fuentes utilizadas.','Informe trazable','AN','Evaluación','Cierre','Conservar trazabilidad','Guía ESPE1, §6; ficha ISO 29110-3-1',5),
 ('29110-3-2','V01','Se definió el alcance de conformidad que se pretende certificar.','Alcance de certificación','GP, CL','Certificación','Preparación','Definir alcance','Guía ESPE1, §6 y ejemplo de Parte 3-2; ficha ISO 29110-3-2',1),
 ('29110-3-2','V02','El expediente reúne la documentación necesaria para una auditoría.','Expediente de certificación','GP, AN','Certificación','Preparación','Preparar expediente','Guía ESPE1, §6; ficha ISO 29110-3-2',2),
 ('29110-3-2','V03','Se seleccionó un organismo certificador competente para el alcance.','Registro del organismo seleccionado','GP, CL','Certificación','Selección','Seleccionar organismo','Guía ESPE1, §6; ficha ISO 29110-3-2',3),
 ('29110-3-2','V04','Se registraron auditoría, decisiones y no conformidades.','Informe y plan de acciones','AN, GP','Certificación','Auditoría','Gestionar hallazgos','Guía ESPE1, §6; ficha ISO 29110-3-2',4),
 ('29110-3-2','V05','La edición vigente y la enmienda aplicable quedaron documentadas.','Ficha normativa actualizada','GP','Certificación','Control documental','Revisar edición','Guía ESPE1, Tabla 6; ficha ISO 29110-3-2',5),
 ('29110-4-1','V01','Se mapearon los procesos del perfil de software al proyecto.','Matriz de procesos','LT, AN','Perfil de software','Planificación','Mapear procesos','Guía ESPE1, §6; ficha ISO 29110-4-1',1),
 ('29110-4-1','V02','Cada tarea seleccionada tiene un responsable y un producto esperado.','Matriz tarea-producto-rol','GP, LT','Perfil de software','Organización','Asignar responsabilidades','Guía ESPE1, §6; ficha ISO 29110-4-1',2),
 ('29110-4-1','V03','Los productos del proyecto son trazables a requisitos y tareas.','Matriz de trazabilidad','AN, DIS','Perfil de software','Diseño','Trazar productos','Guía ESPE1, §6; ficha ISO 29110-4-1',3),
 ('29110-4-1','V04','Las desviaciones del perfil están justificadas y aprobadas.','Registro de tailoring','GP, CL','Perfil de software','Control','Justificar desviaciones','Guía ESPE1, §6; ficha ISO 29110-4-1',4),
 ('29110-4-1','V05','La revisión final confirma que el perfil aplicado es coherente.','Acta de revisión','LT, GP','Perfil de software','Cierre','Revisar aplicación','Guía ESPE1, §6; ficha ISO 29110-4-1',5),
 ('29110-5-1-1','V01','Se confirmó que el proyecto cumple el contexto del Perfil de Entrada.','Justificación de perfil','GP, CL','GP/IS','Contexto','Confirmar aplicabilidad','Guía ESPE1, §6; ficha ISO 29110-5-1-1',1),
 ('29110-5-1-1','V02','Existe un plan pequeño con alcance, tareas, estimaciones y riesgos.','Plan de proyecto','GP','GP','Planificación','Planificar proyecto','Guía ESPE1, §6; ficha ISO 29110-5-1-1',2),
 ('29110-5-1-1','V03','Los requisitos y la solución fueron revisados con el cliente.','Requisitos y diseño revisados','AN, DIS, CL','IS','Requisitos y diseño','Revisar solución','Guía ESPE1, §6; ficha ISO 29110-5-1-1',3),
 ('29110-5-1-1','V04','La implementación conserva pruebas y registros de cambios.','Resultados y control de cambios','PR, LT','IS','Construcción','Construir y probar','Guía ESPE1, §6; ficha ISO 29110-5-1-1',4),
 ('29110-5-1-1','V05','La entrega incluye aceptación y documentación para operar el producto.','Paquete de entrega','GP, CL','GP/IS','Cierre','Entregar producto','Guía ESPE1, §6; ficha ISO 29110-5-1-1',5),
 ('29110-5-1-3','V01','Se registraron los proyectos simultáneos, equipos y recursos compartidos.','Mapa de cartera y recursos','GP','Gestión multi-proyecto','Contexto','Identificar cartera','Guía ESPE1, §6; ficha ISO 29110-5-1-3',1),
 ('29110-5-1-3','V02','Cada proyecto tiene plan, responsable y prioridades coordinadas.','Planes coordinados','GP, LT','Gestión multi-proyecto','Planificación','Coordinar proyectos','Guía ESPE1, §6; ficha ISO 29110-5-1-3',2),
 ('29110-5-1-3','V03','Se controla el impacto de recursos y cambios entre proyectos.','Registro de dependencias','GP','Gestión multi-proyecto','Seguimiento','Gestionar dependencias','Guía ESPE1, §6; ficha ISO 29110-5-1-3',3),
 ('29110-5-1-3','V04','Se registran reutilización de componentes y lecciones aprendidas.','Catálogo de reutilización','LT, ET','Gestión multi-proyecto','Mejora','Reutilizar y aprender','Guía ESPE1, §6; ficha ISO 29110-5-1-3',4),
 ('29110-5-1-3','V05','La dirección revisa resultados agregados y acciones de mejora.','Informe de cartera','GP','Gestión multi-proyecto','Cierre','Mejorar cartera','Guía ESPE1, §6; ficha ISO 29110-5-1-3',5),
 ('29110-5-1-4','V01','Se documentaron objetivos de crecimiento y sostenibilidad de la VSE.','Objetivos de negocio','GP, CL','Gestión avanzada','Contexto','Definir objetivos','Guía ESPE1, §6; ficha ISO 29110-5-1-4',1),
 ('29110-5-1-4','V02','El portafolio y las capacidades de los equipos se revisan periódicamente.','Revisión de portafolio','GP, LT','Gestión avanzada','Planificación','Gestionar portafolio','Guía ESPE1, §6; ficha ISO 29110-5-1-4',2),
 ('29110-5-1-4','V03','Se aplican mediciones y mejora continua a los procesos.','Métricas y plan de mejora','GP, ET','Gestión avanzada','Mejora','Medir y mejorar','Guía ESPE1, §6; ficha ISO 29110-5-1-4',3),
 ('29110-5-1-4','V04','Se gestiona la reutilización y la transferencia entre proyectos.','Registro de activos reutilizables','LT','Gestión avanzada','Operación','Gestionar activos','Guía ESPE1, §6; ficha ISO 29110-5-1-4',4),
 ('29110-5-1-4','V05','El cierre considera soporte al cliente, instalación y retiro cuando corresponda.','Plan de transición y soporte','GP, CL','Gestión avanzada','Cierre','Planificar transición','Guía ESPE1, §6; ficha ISO 29110-5-1-4',5),
 ('29110-5-3','V01','Se definieron gobierno, alcance y catálogo del servicio.','Catálogo y gobierno del servicio','GP, LT','Servicio','Gobierno','Definir servicio','Guía ESPE1, §6; ficha ISO 29110-5-3',1),
 ('29110-5-3','V02','Se controlan niveles, disponibilidad y continuidad acordados con el cliente.','Acuerdo y métricas de servicio','GP, CL','Servicio','Control','Controlar servicio','Guía ESPE1, §6; ficha ISO 29110-5-3',2),
 ('29110-5-3','V03','La relación con el cliente tiene responsables y registros.','Actas y contactos del servicio','GP, CL','Servicio','Relación','Gestionar relación','Guía ESPE1, §6; ficha ISO 29110-5-3',3),
 ('29110-5-3','V04','Los incidentes se registran, priorizan y cierran con evidencia.','Registro de incidentes','ET','Servicio','Incidentes','Resolver incidentes','Guía ESPE1, §6; ficha ISO 29110-5-3',4),
 ('29110-5-3','V05','Se revisan resultados del servicio y acciones de mejora.','Informe de servicio','GP, LT','Servicio','Mejora','Revisar servicio','Guía ESPE1, §6; ficha ISO 29110-5-3',5),
 ('29110-5-4','V01','Se relacionaron eventos y prácticas ágiles con actividades del Perfil Básico.','Matriz ágil-Perfil Básico','LT, ET','Ágil','Mapeo','Relacionar prácticas','Guía ESPE1, §6; ficha ISO 29110-5-4',1),
 ('29110-5-4','V02','El backlog mantiene requisitos, prioridades y criterios de aceptación.','Backlog trazable','AN, CL','Ágil','Planificación','Gestionar backlog','Guía ESPE1, §6; ficha ISO 29110-5-4',2),
 ('29110-5-4','V03','Cada iteración conserva planificación, revisión y retrospectiva.','Registros de iteración','GP, ET','Ágil','Iteración','Ejecutar iteración','Guía ESPE1, §6; ficha ISO 29110-5-4',3),
 ('29110-5-4','V04','Las evidencias y productos de trabajo se mantienen trazables durante los cambios.','Historial y evidencias','LT, PR','Ágil','Control','Mantener trazabilidad','Guía ESPE1, §6; ficha ISO 29110-5-4',4),
 ('29110-5-4','V05','El incremento se valida con el cliente y alimenta la mejora siguiente.','Aceptación y retrospectiva','CL, ET','Ágil','Cierre de iteración','Validar incremento','Guía ESPE1, §6; ficha ISO 29110-5-4',5),
 ('29110-5-6-1','V01','Se confirmó que el producto combina hardware y software y aplica el perfil de Entrada.','Justificación de ingeniería de sistemas','GP, CL','Sistema','Contexto','Confirmar aplicabilidad','Guía ESPE1, §6; ficha ISO 29110-5-6-1',1),
 ('29110-5-6-1','V02','Se definieron requisitos del sistema y límites entre componentes.','Especificación del sistema','AN, DIS','Sistema','Definición','Definir sistema','Guía ESPE1, §6; ficha ISO 29110-5-6-1',2),
 ('29110-5-6-1','V03','La arquitectura integra interfaces de hardware y software.','Arquitectura de sistema','DIS, LT','Sistema','Diseño','Diseñar integración','Guía ESPE1, §6; ficha ISO 29110-5-6-1',3),
 ('29110-5-6-1','V04','La integración y las pruebas del sistema tienen resultados registrados.','Resultados de integración','PR, ET','Sistema','Realización','Integrar y probar','Guía ESPE1, §6; ficha ISO 29110-5-6-1',4),
 ('29110-5-6-1','V05','La entrega incluye configuración, operación y mantenimiento del sistema.','Paquete de sistema','GP, LT','Sistema','Entrega','Transferir sistema','Guía ESPE1, §6; ficha ISO 29110-5-6-1',5),
 ('29110-5-6-2','V01','Se confirmó que el proyecto de sistema aplica el Perfil Básico.','Justificación de ingeniería de sistemas','GP, CL','Sistema','Contexto','Confirmar aplicabilidad','Guía ESPE1, §6; ficha ISO 29110-5-6-2',1),
 ('29110-5-6-2','V02','El plan cubre gestión del proyecto y definición-realización del sistema.','Plan de sistema','GP, LT','Sistema','Planificación','Planificar sistema','Guía ESPE1, §6; ficha ISO 29110-5-6-2',2),
 ('29110-5-6-2','V03','Los requisitos, arquitectura e interfaces son trazables.','Matriz de trazabilidad del sistema','AN, DIS','Sistema','Diseño','Trazar sistema','Guía ESPE1, §6; ficha ISO 29110-5-6-2',3),
 ('29110-5-6-2','V04','Se verificaron componentes, integración y comportamiento del sistema.','Plan y resultados de verificación','PR, ET','Sistema','Verificación','Verificar sistema','Guía ESPE1, §6; ficha ISO 29110-5-6-2',4),
 ('29110-5-6-2','V05','La aceptación y transferencia del sistema quedaron registradas.','Acta de aceptación y transferencia','GP, CL','Sistema','Cierre','Aceptar sistema','Guía ESPE1, §6; ficha ISO 29110-5-6-2',5)
)
INSERT INTO item_verificacion(apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo,proceso,actividad,tarea,evidencia_esperada,fuente_documental,referencia_documental,fuente_url,estado_validacion)
SELECT a.id,d.codigo,d.enunciado,d.producto,d.rol,d.orden,TRUE,d.proceso,d.actividad,d.tarea,
       d.producto,'Guía de actividad práctica ISO/IEC 29110 ESPE1; ficha oficial ISO/IEC '||d.norma_codigo,
       d.referencia,n.enlace_oficial,'PENDIENTE_VALIDACION'
FROM datos d JOIN norma n ON n.codigo=d.norma_codigo JOIN apartado a ON a.norma_id=n.id AND a.codigo='NORM-01'
ON CONFLICT (apartado_id,codigo) DO UPDATE SET
 enunciado=EXCLUDED.enunciado,producto_esperado=EXCLUDED.producto_esperado,rol_responsable=EXCLUDED.rol_responsable,
 orden=EXCLUDED.orden,proceso=EXCLUDED.proceso,actividad=EXCLUDED.actividad,tarea=EXCLUDED.tarea,
 evidencia_esperada=EXCLUDED.evidencia_esperada,fuente_documental=EXCLUDED.fuente_documental,
 referencia_documental=EXCLUDED.referencia_documental,fuente_url=EXCLUDED.fuente_url;


-- Conservar fixtures y respuestas históricas sin mezclarlos con el conjunto académico activo.
-- No se eliminan respuestas, evidencias ni la membresía congelada de cierres anteriores.
UPDATE item_verificacion i SET activo=FALSE
FROM apartado a JOIN norma n ON n.id=a.norma_id
WHERE i.apartado_id=a.id AND a.codigo='DEMO-01'
  AND i.estado_validacion='DEMO_NO_NORMATIVO'
  AND EXISTS (SELECT 1 FROM apartado ac WHERE ac.norma_id=n.id AND ac.codigo='NORM-GP');
UPDATE apartado a SET activo=FALSE
WHERE a.codigo='DEMO-01' AND EXISTS (SELECT 1 FROM apartado ac
    WHERE ac.norma_id=a.norma_id AND ac.codigo='NORM-GP');
