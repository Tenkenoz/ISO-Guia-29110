# Registro de defectos — ISO-Guía 29110

## Propósito y uso

Este formato conserva información suficiente para reproducir, priorizar y verificar
la corrección de un defecto. Crear un registro por defecto, relacionarlo con el
caso y requisito, y actualizarlo hasta el cierre. No registrar secretos, datos
personales ni documentos ISO protegidos; usar datos ficticios y evidencia depurada.

## Estados

| Estado | Uso |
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
Versión / commit probado:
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
Commit relacionado con la corrección:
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
Versión / commit probado: no aplica; ejemplo sin ejecución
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
Commit relacionado con la corrección: no aplica
Resultado de la prueba de regresión: no ejecutada
Notas / dependencia: reemplazar únicamente con observación reproducible real
```

## Revisión y cierre

Antes de aceptar un defecto, comprobar que los pasos lo reproducen y que el
resultado esperado proviene de un requisito o decisión aprobada. Para cerrar,
vincular el commit de corrección y una regresión ejecutada; si falta alguno, mantener
el estado correspondiente y no declarar el defecto resuelto.
