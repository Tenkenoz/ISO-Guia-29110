# AV-02 — Seguimiento de integración final de Sprint3

> Estado vigente:base publicada b00a7b6/V11; ampliación78 ítems/14 partes en PR72. Ver IP-01 y evidence/s3-checklists para125 pruebas backend/140 frontend/36 integradas y220 muestras locales. El contenido inferior registra una ejecución anterior; no es el estado pendiente de los PR ya integrados.

## Registro histórico conservado

Fecha:13/12/2026. Responsable:Erick Obando. Estado:candidata de entrega, no cierre académico.

## Avance observado

Jonathan #66 está integrado en develop (`d40aaf9`), con aprobación asistida autorizada por Erick y CI del PR/develop aprobado. Los pendientes de #15/#16/#23 se concentran en #17 por decisión del titular; sus cierres administrativos no prueban cumplimiento de requisitos. Consulta reproducible del repositorio:30 PR fusionados y1 issue abierta (#17); datos exactos en `docs/testing/evidence/s3-final/repository-state.json`. No se usa la proporción de issues cerradas como porcentaje funcional.

La candidata #17 corrige admin, móvil, historial, acciones y XLSX; actualiza manuales e informe y añade evidencia ejecutable. Código probado `1b0b32f`, 120 pruebas backend y140 frontend; IP-01 documenta entorno y alcance. No se inventan horas invertidas ni métricas de rendimiento externo.

## Riesgos vivos

| Riesgo | Impacto | Tratamiento / estado |
|---|---|---|
| R-F01 Fuentes normativas completas no disponibles | No puede aceptarse cobertura de14 partes | Obtener fuente autorizada y validación; no fabricar ítems normativos |
| R-F02 Instalación externa/manual por otra persona | RNF06 y aceptación documental pendientes | Ejecutar MT01§15.2 y validación humana real |
| R-F03 Rendimiento solo local | RNF04 de laboratorio sin acreditar | Medir ficha/checklist completo en equipo exigido |
| R-F04 Corrección propia sin revisión independiente | No se puede integrar/aceptar #17 | PR a develop y revisión de Carlos o Jonathan; no autoaprobar |
| R-F05 ISO bloquea HTTP con403 | Verificación directa de enlaces no concluyente | Mantener evidencia403 y contraste indexado separado |
| R-F06 Membresía histórica anterior no inferible | Algunos cierres previos conservan limitación histórica | V10 rellena solo cuando respuestas/conteos coinciden; revisión explícita si sobran respuestas |
| R-F07 Advertencias de lint/estiloXLSX | Deuda de calidad no bloqueante en casos probados | Declaradas; no afirmar cero advertencias |

## Solicitud de cambio SC-F01

Solicitante:Erick, instrucciones de13/12/2026. Cambio:integrar primero la entrega funcional original de Jonathan y trasladar sus remanentes a #17. Justificación:desbloquear la entrega final sin ampliar responsabilidades de Jonathan. Impacto:misma issue integral de Erick; conserva requisitos, autoría e historial; las correcciones propias se revisan aparte. Implementación de coordinación:#66 fusionado y #17 In progress; alcance y comentarios conservados en GitHub. No modifica el criterio de revisión ajena ni acepta firmas/validaciones inexistentes.

## Cierre

Sprint3 y #17 permanecen abiertos hasta revisión/integración/publicación y evidencias externas. El paquete candidato no debe presentarse como aceptación definitiva. ACT-ACE preparada en `docs/entrega/ACT-ACE-candidata.md`.
