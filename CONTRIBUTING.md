# Contribuir a ISO-Guía 29110

## Antes de desarrollar

1. Trabaja desde una issue con criterio de aceptación y responsable.
2. Actualiza `develop` y crea una rama descriptiva: `feature/`, `docs/`, `test/`,
   `data/`, `fix/` o `chore/`.
3. No hagas cambios directos en `main` ni `develop`.

## Cambios y commits

- Mantén cada commit pequeño y coherente.
- Usa Conventional Commits, por ejemplo: `feat(checklist): registrar respuesta C/P/NC/NA`.
- Incluye pruebas o evidencia manual reproducible y actualiza la documentación o
  trazabilidad que corresponda.
- No subas secretos, `.env`, datos personales ni copias de normas ISO protegidas.

## Pull requests

- Abre el PR hacia `develop`.
- Explica el requisito o issue, cambios, cómo probar y evidencia.
- Solicita revisión de otro integrante; nadie aprueba su propio PR como única revisión.
- Corrige los comentarios antes de fusionar.

## Criterio de terminado

Un cambio está terminado cuando cumple los criterios de aceptación, tiene pruebas o
evidencia, documentación y trazabilidad actualizadas, revisión realizada y PR
integrado sin defectos bloqueantes.
