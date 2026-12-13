# IP-01 — Informe de pruebas de integración final

Fecha: 13/12/2026. Responsable técnico: Erick Obando con asistencia de Hermes. No se atribuye ejecución manual a otro integrante.

Código probado: `1b0b32f9af4823715e5b15c9f7b8513f50e6256c`; base integrada `d40aaf966b80c93adcbb69056d27395118375f69` (Jonathan #66, CI aprobado). Las modificaciones documentales posteriores no alteran el código probado.

## Entorno y ejecución

Equipo local Linux; JDK 21.0.12.1 con javac; Docker 29.10.0; PostgreSQL16 desechable con migraciones productivas y perfil demo; JAR real, Vite y Chromium. Cuentas, organizaciones y archivos sintéticos; secretos generados fuera de Git. El harness asigna puertos libres y retira los procesos/contenedor propios.

- Backend `./mvnw -B clean verify`: 120 pruebas, 0 fallos/errores/omitidas (XML Surefire).
- Frontend: lint salida0 con19 advertencias; 140 pruebas en13 archivos y build correcto.
- Contratos: tres YAML validados (12,29,37 rutas). No equivale a probar toda la semántica de OpenAPI.
- Flujo `tests/e2e/erick_final_integration.py`: resultado y casos individuales en `evidence/s3-final/acceptance.json`. PostgreSQL/HTTP/navegador reales; no mocks.
- PDF del manual: `tests/docs/test_user_manual_pdf.py` prueba incrustación de captura y pie de figura; pasó tras fallar inicialmente con cero imágenes.

## Casos y trazabilidad

| Grupo | Verificación | Requisitos |
|---|---|---|
| Métricas | sin respuestas, todos NA, C/P/NC/NA, porcentajes, tablero, brechas | RF09–12 |
| Evidencia | enlace y archivo UTF8 por API, descarga, edición mantiene responsable, consultor rechazado | RF08, RNF03 |
| Acciones | registro e historial reales, persistencia tras reinicio; lifecycle C/NA en tests backend/frontend | RF12, RNF02 |
| Exportación | PDF/XLSX abiertos con pypdf/openpyxl, acción/evidencia presentes, sin fórmulas inyectadas; paginación PDF | RF13 |
| Historial | reapertura/refinalización e ítems desactivados, segunda desactivación y backfill V10 en PostgreSQL | RF14, RN08 |
| Roles | 401/403 y propietario, consultor sin exportación, mantenimiento solo administrador | RNF03, RF15 |
| Navegación | pestañas y teclado administrativo, móvil390px, recarga, descarga real | RNF07 |
| Usabilidad | dos clics instrumentados ficha→respuesta persistida, con sesión/organización existentes | RNF01 local |

## Defectos y regresión

S3F01 producto/evidencia en admin; S3F02 overflow móvil; S3F03 descripción estructurada omitida en XLSX; S3F04 respuesta excluida reaparece en informe; S3F05 acción inaccesible al pasar a C/NA; S3F06 errores de carga confundidos con ausencia y borrado sin confirmación. Todas tienen corrección candidata y regresión local; aceptación por otro integrante y merge pendientes. Se rechazó la primera heurística de membresía por fallar ante segunda desactivación y se implementó membresía persistida.

No fueron defectos del producto: expectativa del harness sobre campo legado actionText y selectores de «Nueva familia»/«Iniciar evaluación»; se corrigieron contrastando el contrato y DOM reales.

## Límites de aceptación

No certifica fuentes normativas de14 checklists, revisión humana del manual, segundo equipo físico ni RNF04 en laboratorio. Enlaces directos ISO403: no concluyentes; la corroboración indexada oficial se registra separada, no se transforma en HTTP200. El XLSX conserva una advertencia de estilo de openpyxl, sin impedir apertura. Resultado local no es aprobación de PR ni aceptación docente.

## Repetición

Con JDK21 en JAVA_HOME y Docker disponible: `cd backend && ./mvnw -B clean verify`; frontend `npm ci && npm run lint && npm test && npm run build`. Instalar requests/playwright/pypdf/openpyxl/reportlab/Pillow en un venv fuera del repo y Chromium con `python -m playwright install chromium`; desde raíz ejecutar `python tests/e2e/erick_final_integration.py`, `python tests/e2e/admin_responsive.py` y `python tests/docs/test_user_manual_pdf.py`. ISOGUIA_QA_DIR cambia el destino local de evidencia. No guardar logs de arranque con secretos en Git.
