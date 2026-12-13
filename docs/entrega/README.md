# Entrega técnica candidata — ISO-Guía 29110

Preparada13/12/2026 por Erick Obando con asistencia declarada de IA. Asociada a #17; base integrada Jonathan #66 (`d40aaf9`), correcciones de código `1b0b32f`. No certifica cierre académico ni cumplimiento normativo.

## Abrir

- Informe: `../informe-tecnico/informe-integracion-candidato.pdf` y fuentes MD/TEX.
- Manual técnico: `../manual-tecnico/MT-01-manual-tecnico.pdf` y fuentes MD/TEX.
- Manual usuario: `../manual-usuario/manual-usuario.pdf`, fuente MD y capturas.
- Manual administrador: `../manual-administrador/` (conservar la entrega de Jonathan).
- Presentación: `presentacion-candidata.pptx` y `.pdf`,8 diapositivas.
- Guion de600 segundos: `GUION-DEMO.md`; aún no ensayado por el equipo.
- IP01: `../testing/IP-01-INTEGRACION-FINAL.md`.
- AV02: `../evidencias-iso29110/AV-02-integracion-final.md`.
- Reportes y capturas sintéticas: `../testing/evidence/s3-final/`.
- Trazabilidad, checklist, acta no firmada y notas de versión:esta carpeta.

## Reproducir

Ver IP01 y manual técnico para JDK21, Docker/PostgreSQL y pruebas. La presentación se regenera con `python generar_presentacion.py` desde esta carpeta, con python-pptx y Pillow instalados; los PDF LaTeX requieren pdflatex. No versionar secretos ni runtime logs.

## Estado

120 backend,140 frontend,35 verificaciones HTTP/Chromium, cinco pestañas móviles. Falta revisión independiente/integración, fuentes autorizadas y checklists definitivos, validación de manual por otra persona, segundo equipo físico, RNF04 en laboratorio y ensayo/aceptación reales. Consultar CHECKLIST-ENTREGA.md.
