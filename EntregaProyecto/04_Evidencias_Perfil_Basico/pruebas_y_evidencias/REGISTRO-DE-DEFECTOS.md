# Registro de defectos — ISO-Guía 29110

## Propósito y uso

Este formato conserva información suficiente para reproducir, priorizar y verificar
la corrección de un defecto. Crear un registro por defecto, relacionarlo con el
caso y requisito, y actualizarlo hasta el cierre. No registrar secretos, datos
personales ni documentos ISO protegidos; usar datos ficticios y evidencia depurada.

## Estados

|---|---|
| Nuevo | Detectado y registrado; aún no triado |
| Aceptado | Reproducido y priorizado para corrección |
| En curso | Corrección en desarrollo |
| Corregido | Existe una corrección candidata; falta regresión |
| Cerrado | Regresión aprobada y evidencia vinculada |
| Reabierto | La regresión falla o el defecto reaparece |
| Rechazado | No se confirma como defecto; incluir justificación y revisor |
| Bloqueado | No puede avanzar; registrar dependencia |

## Severidad

| Nivel | Definición |
|---|---|
| Crítica | Pérdida/exposición grave de datos, acceso no autorizado generalizado, corrupción de resultados o sistema indisponible sin alternativa |
| Alta | Función obligatoria inutilizable, cálculo incorrecto que afecta evaluaciones, o defecto grave de seguridad sin alternativa razonable |
| Media | Función afectada con alternativa viable; impacto parcial en datos, flujo o comprensión |
| Baja | Impacto visual, textual o menor que no impide completar el flujo |

Severidad describe impacto. Prioridad de corrección se acuerda durante triage según
impacto, urgencia, alcance y riesgo; no inferir prioridad solo de la severidad.

## Plantilla (copiar por defecto)

```text
ID del defecto:
Título:
Fecha de detección (AAAA-MM-DD):
Módulo afectado:
Requisito relacionado (RF/RNF):
Caso de prueba relacionado:
Versión / contribuciones probado:
Ambiente (SO, navegador, configuración):
Descripción:
Pasos para reproducir:
  1.
  2.
  3.
Resultado esperado:
Resultado obtenido:
Severidad (Crítica / Alta / Media / Baja):
Prioridad (acordada en triage):
Evidencia (ruta/enlace depurado):
Responsable:
Estado:
contribuciones relacionado con la corrección:
Resultado de la prueba de regresión (caso, fecha, ejecutor, resultado):
Notas / dependencia:
```

## Ejemplo ficticio — solo ilustrativo

> **FICTICIO: no corresponde a una ejecución real ni a un defecto confirmado del producto.**

```text
ID del defecto: DEF-EJEMPLO-001
Título: El filtro ficticio de biblioteca conserva una consulta anterior
Fecha de detección (AAAA-MM-DD): 2026-11-29 (fecha ilustrativa del ejemplo)
Módulo afectado: M1 Biblioteca
Requisito relacionado (RF/RNF): RF-01 (catálogo canónico de REQ-01)
Caso de prueba relacionado: CP-15 (escenario hipotético)
Versión / contribuciones probado: no aplica; ejemplo sin ejecución
Ambiente (SO, navegador, configuración): no aplica
Descripción: Al cambiar el texto de búsqueda hipotético, se mostrarían resultados previos.
Pasos para reproducir:
  1. Escribir “Norma A” en el buscador hipotético.
  2. Cambiar el texto a “Norma B”.
  3. Consultar los resultados.
Resultado esperado: resultados correspondientes a “Norma B”.
Resultado obtenido: conservaría los de “Norma A” (supuesto ilustrativo).
Severidad (Crítica / Alta / Media / Baja): Baja (solo ilustrativa)
Prioridad (acordada en triage): no asignada; ejemplo
Evidencia (ruta/enlace depurado): ninguna; ejemplo sin ejecución
Responsable: no asignado
Estado: Ficticio — no registrar como defecto real
contribuciones relacionado con la corrección: no aplica
Resultado de la prueba de regresión: no ejecutada
Notas / dependencia: reemplazar únicamente con observación reproducible real
```

## Revisión y cierre

Antes de aceptar un defecto, comprobar que los pasos lo reproducen y que el
resultado esperado proviene de un requisito o decisión aprobada. Para cerrar,
vincular el contribuciones de corrección y una regresión ejecutada; si falta alguno, mantener
el estado correspondiente y no declarar el defecto resuelto.

## Registros reales — integración de Sprint 2

Ejecución 2026-12-11, contribuciones candidato `versión documentada`.
Los pasos de reproducción, causa, corrección y evidencia se documentan en
[EVALUACION-S2-ACEPTACION](EVALUACION-S2-ACEPTACION.md). Estas correcciones
están verificadas localmente; su aceptación remota y merge siguen pendientes.

| ID | Defecto | Severidad | Requisito / contexto | Estado de entrega |
|---|---|---|---|---|
| S2-INT-01 | Búsqueda ausente en organizaciones provoca `lower(bytea)` y HTTP 500. | Alta | RF-05 / bloqueo de RF-06 | Corregido; regresión local aprobada, integración pendiente. |
| S2-INT-02 | Fixtures H2 colisionan con organización id=12 y fallan CI. | Alta | Calidad de entrega de #13 | Corregido; suite local aprobada, CI actualizado pendiente. |
| S2-INT-03 | Contrato compartido pierde rutas planificadas ajenas a #13. | Media | RNF-05 / coordinación | Corregido; contratos separados, revisión e integración pendientes. |
| S2-INT-04 | Redespacho `/error` enmascara 400/404/409 como 401. | Alta | RF-06/RF-07 / RNF-03 | Corregido; regresión HTTP real aprobada, integración pendiente. |

Responsable de las correcciones: Erick Obando, con asistencia técnica de Hermes/OpenCode.
Revisión de otro integrante y aceptación en `develop`: pendientes. La prioridad de
entrega es resolver los bloqueos de Sprint 2 antes de iniciar Sprint 3.

## Candidata final de Erick — 13/12/2026

Código `versión documentada`, base `versión documentada`; todas las correcciones siguientes tienen regresión local aprobada, pero requier e integración. No se marcan cerradas por mero resultado local.

| ID | Hallazgo | Corrección y evidencia | Estado |
|---|---|---|---|
| S3F-01 | Administración sobrescribe producto con evidencia | Mapeo/SQL independientes; AdminApiIntegrationTest | Corregido en candidata |
| S3F-02 | Normas móvil390px ensancha a836px | minmax(0,1fr) y mínimos de hijos; admin_responsive.py, cinco pestañas | Corregido en candidata |
| S3F-03 | XLSX omite descripción estructurada | XlsxReportWriter y regresión ReportingIntegrationTest; lectura openpyxl | Corregido en candidata |
| S3F-04 | Historial recupera respuesta excluida al refinalizar | V10 membresía exacta; HistoryPostgresIntegrationTest y migración PostgreSQL | Corregido en candidata |
| S3F-05 | Acción existente inaccesible tras pasar a C/NA | Lectura conservada, edición solo P/NC; lifecycle backend/frontend | Corregido en candidata |
| S3F-06 | Error de acción oculto y eliminación sin confirmar | Diferencia404/403/5xx/red y confirmación UI;140 pruebas frontend | Corregido en candidata |
| S3F-07 | Manual PDF no incrusta capturas | Generador ReportLab y test de imagen/pie; PDF regenerado | Corregido en candidata |

Límites activos: fuentes normativas, instalación externa, validación humana, RNF04 de laboratorio y aprobación independiente. IP01/AV02 y checklist de entrega mantienen esos controles abiertos.
