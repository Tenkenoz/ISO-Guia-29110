# Entrega técnica candidata — ISO-Guía 29110

Preparada 13/12/2026 por Erick Obando con asistencia declarada de IA. Asociada a #17; base integrada Jonathan #66 (`d40aaf9`), correcciones de código `1b0b32f`. No certifica cierre académico ni cumplimiento normativo.

## Abrir

- Informe: `../informe-tecnico/informe-integracion-candidato.pdf` y fuentes MD/TEX.
- Manual técnico: `../manual-tecnico/MT-01-manual-tecnico.pdf` y fuentes MD/TEX.
- Manual usuario: `../manual-usuario/manual-usuario.pdf`, fuente MD y capturas.
- Manual administrador: `../manual-administrador/` (conservar la entrega de Jonathan).
- Presentación: `presentacion-candidata.pptx` y `.pdf`, 8 diapositivas.
- Guion de 600 segundos: `GUION-DEMO.md`; aún no ensayado por el equipo.
- IP01: `../testing/IP-01-INTEGRACION-FINAL.md`.
- AV02: `../evidencias-iso29110/AV-02-integracion-final.md`.
- Reportes y capturas sintéticas: `../testing/evidence/s3-final/`.
- Trazabilidad, checklist, acta no firmada y notas de versión: esta carpeta.

## Reproducir

Ver IP01 y manual técnico para JDK 21, Docker/PostgreSQL y pruebas. La presentación se regenera con `python generar_presentacion.py` desde esta carpeta, con python-pptx y Pillow instalados; el informe se regenera desde la raíz con `python docs/informe-tecnico/generar_informe.py` (Pandoc, LuaLaTeX completo, Pillow, fontconfig y Times New Roman instalada con licencia, sin sustitución). Los demás PDF LaTeX mantienen su generador original. La presentación PDF se exporta desde el PPTX regenerado. No versionar secretos ni runtime logs.

Pruebas documentales: `python -m unittest discover -s tests/docs -v` (Pillow, ReportLab, pypdf y PyMuPDF). Comprueban secciones y conteo SQL, declaración atribuida con pendiente explícito, formato TEX, fuente/tamaño/sangría del PDF real e imágenes del manual. Son comprobaciones documentales; no sustituyen el CI de la aplicación.

## Seguimiento de revisión #68

- Declaración de IA consolidada para Erick, Carlos y Jonathan. Uso de Codex por Sebastián confirmado expresamente por Erick el 13 de diciembre de 2026; no equivale a una declaración directa de Sebastián. Siguen pendientes su confirmación directa y el alcance detallado de la asistencia, solicitados en #68; no se conocen modelo, prompts ni partes asistidas.
- Requisitos, modelo de 16 tablas hasta V10, diagrama E-R y justificación tecnológica integrados en el informe; PDF regenerado con Times New Roman 12, interlineado 1,5 y sangría 1,27 cm.
- Bloque 3 del guion propuesto repartido: Jonathan presenta biblioteca/mapa (30 s), Carlos ficha/fuentes/acceso (60 s). Requiere acuerdo del equipo; no es un ensayo realizado.
- Observaciones de código no bloqueantes conservadas para seguimiento: dos peticiones por ítem respondido en `ActionEditor` (medir con contenido completo en RNF-04) y detección de 404 por texto en `isMissingAction` (migrar a código HTTP con regresiones en una entrega revisada). No se modificó el código ya revisado para resolver observaciones documentales.
- MT-01 conserva el SHA del código candidato; actualizar al SHA de merge solo después de una integración real, autorizada y verificada. Este cambio no fusiona #68 ni sustituye aprobaciones.

## Estado

120 backend, 140 frontend, 35 verificaciones HTTP/Chromium, cinco pestañas móviles. Falta revisión independiente/integración, fuentes autorizadas y checklists definitivos, validación de manual por otra persona, segundo equipo físico, RNF04 en laboratorio y ensayo/aceptación reales. Consultar CHECKLIST-ENTREGA.md.
