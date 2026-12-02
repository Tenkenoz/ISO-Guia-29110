# EDT-01 — Enunciado de trabajo

## Identificación

- Proyecto: ISO-Guía 29110.
- Contexto: proyecto académico de Aseguramiento de la Calidad del Software.
- Cliente académico: docente de la asignatura y equipo del Grupo 1.
- Repositorio: `Tenkenoz/ISO-Guia-29110`.

## Necesidad

Las organizaciones muy pequeñas necesitan una forma clara de consultar la familia
ISO/IEC 29110 y de reconocer, mediante evidencia, su nivel de aplicación de los
procesos y productos de trabajo. La solución debe convertir esa consulta en una
evaluación trazable y comprensible.

## Objetivo

Desarrollar una aplicación web extensible que sirva como biblioteca digital de la
familia ISO/IEC 29110 y como herramienta de autoevaluación organizacional. Debe
permitir consultar fuentes oficiales, responder listas de verificación, adjuntar
evidencias, calcular cumplimiento, visualizar brechas y generar resultados
revisables.

## Alcance

### Núcleo obligatorio

1. Biblioteca de normas, navegación, agrupación, búsqueda y mapa de la familia.
2. Fichas con código, título, edición, propósito, audiencia, relaciones, fuente y
   tipo de acceso.
3. Enlaces oficiales verificables sin copiar documentos ISO protegidos.
4. Organizaciones, evaluaciones y checklist con valores C, P, NC y NA.
5. Observaciones, responsables, fechas y referencias de evidencia.
6. Métricas, estado, brechas y acciones de mejora.

### Alcance de ampliación

- Exportación de resultados en PDF/XLSX.
- Administración de contenido, usuarios y roles.
- Historial y comparación de evaluaciones.

## Exclusiones

- Redistribuir documentos ISO/IEC sujetos a derechos de autor.
- Usar datos personales o evidencia real no autorizada en la demostración.
- Presentar contenido de normas sin fuente o edición verificable.
- Comprometer una tecnología final antes de la decisión técnica del equipo.

## Regla de negocio central

`Cumplimiento (%) = ((C + 0,5 × P) / (T − NA)) × 100`.

Si no hay respuestas registradas, el resultado es `0 %` y el estado es `No
iniciado`. Si todos los ítems son No aplica (`T − NA = 0`), el estado es **Sin
ítems aplicables**, sin porcentaje y excluido de los promedios del tablero
(REQ-01, RN-04). Los estados son: 1–39 En inicio; 40–79 En progreso; 80–99 Casi
conforme; 100 Conforme.

## Criterios de aceptación de producto

- El flujo biblioteca → ficha → evaluación → respuestas/evidencias → tablero se
  puede demostrar con una organización de ejemplo.
- Las pruebas cubren fórmula, límites de estado y caso NA.
- Cada dato sobre normas tiene fuente oficial, paráfrasis propia y tipo de acceso.
- El sistema conserva evaluaciones y presenta brechas accionables.
- La documentación, el historial Git y las evidencias muestran aportes y revisión
  del equipo.

## Interesados y dependencias

- Erick Obando: líder del proyecto, planificación, métricas, tablero e integración.
- Jonathan Jaguaco: frontend, seguridad y biblioteca.
- Carlos Caiza: requisitos, datos y contenido.
- Sebastián Lasso: evaluación, QA, evidencias y pruebas.
- Dependencias abiertas: confirmar con el docente la autorización para un equipo de
  cuatro miembros y la fecha oficial de entrega en Moodle.
