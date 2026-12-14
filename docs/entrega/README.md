# Entrega técnica — ISO-Guía29110

Base publicada:main b00a7b6, V11. Ampliación de checklists probada:9441b38, PR #72 hacia develop; no está desplegada hasta revisión, integración y promoción verificadas.

## Documentos y evidencia

- Informe técnico:../informe-tecnico/informe-integracion-candidato.pdf (nombre conservado para no romper enlaces), fuente MD/TEX y generador.
- Manual técnico:../manual-tecnico/MT-01-manual-tecnico.pdf.
- Manual de usuario:../manual-usuario/manual-usuario.pdf.
- Manual de administrador:../manual-administrador/MANUAL-ADMINISTRADOR.pdf.
- Presentación y guion de10 diapositivas:archivos de esta carpeta; demo en6–7 y cierre con logros/trabajos futuros.
- Pruebas actuales:../testing/evidence/s3-checklists/ y IP01. Las evidencias anteriores s3-final se conservan como históricas.
- Procedencia y alcance:../evidencias-iso29110/CHK-01-checklists-normativos.md.
- RNF04:protocolo, diagnóstico local con220 muestras y datos CSV/JSON; no laboratorio acreditado.

## Contenido y publicación

La ampliación tiene78 ítems académicos trazables para14 partes:13 filas de Tabla7 en el Perfil Básico y cinco por cada otra parte. No es una transcripción íntegra ni certificación ISO. Los fixtures DEMO anteriores permanecen guardados pero inactivos; sus respuestas/evidencias y cierres históricos no se borran. Evaluaciones abiertas usan el conjunto activo; los cierres V10 conservan membresía.

Declaración de Sebastián sobre Codex recibida por Erick:usó asistencia para programar bajo su propia dirección; no se inventan modelo, prompts o archivos concretos.

## Reproducir

Backend con JDK21/Docker:`cd backend && ./mvnw -B clean verify`. Frontend:`npm ci && npm run lint && npm test && npm run build`. Flujo completo:`ISOGUIA_MEASURE_RNF04=1 python tests/e2e/erick_final_integration.py` con el venv QA y JAVA_HOME. Informe:`python docs/informe-tecnico/generar_informe.py`, con Pandoc/LuaLaTeX, Times New Roman instalada con licencia y Pillow. Pruebas documentales:`python -m unittest discover -s tests/docs -v`.

Ver CHECKLIST-ENTREGA.md para controles externos todavía no acreditados. No contiene contraseñas, firmas ni aceptación inventadas.
