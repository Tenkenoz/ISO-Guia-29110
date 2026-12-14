# Erick — aceptación técnica local de Sprint 3, fase E (#17)

> Estado vigente:base publicada b00a7b6/V11; ampliación78 ítems/14 partes en PR72. Ver IP-01 y evidence/s3-checklists para125 pruebas backend/140 frontend/36 integradas y220 muestras locales. El contenido inferior registra una ejecución anterior; no es el estado pendiente de los PR ya integrados.

## Registro histórico conservado

## Alcance y estado

Implementados RF-09/RF-10 (métricas/estados), RF-11 (tablero) y RF-13/M6 (PDF y XLSX). Base integrada: `c60d5e9`, que incluye S2 y los PR parciales #52/#53 de Carlos. **Estado: pruebas locales ejecutadas; revisión de otro integrante y merge a develop pendientes.** No cierra #17 ni sustituye la fase F, la aceptación académica o el trabajo de #15/#16/#23.

Asistencia: coordinación Hermes y dos trabajadores OpenCode con `opencode/deepseek-v4.1-flash-free#low`; precios de entrada/salida cero comprobados en catálogo al iniciar. Se inspeccionaron los artefactos y se repitieron verificaciones centralmente; las respuestas de los modelos no se tomaron como prueba de ejecución.

## Resultados observados

| Nivel | Comando/entorno | Resultado |
|---|---|---|
| Backend completo | `./mvnw -B clean verify`, JDK 21 y Docker/PostgreSQL/Testcontainers, después de integrar #52/#53 | 80 pruebas, cero fallos, errores u omitidas; totales XML Surefire |
| Frontend | `npm test` | 97 pruebas, 10 archivos aprobados |
| Lint | `npm run lint` | Salida 0; 13 advertencias, incluidas advertencias nuevas de efectos y optional chaining en tests; no se presentan como cero advertencias |
| Build frontend | `npm run build` | TypeScript/Vite correctos |
| Aceptación ejecutable | `tests/e2e/erick_phase_e.py`, JAR real, PostgreSQL 16 y Chromium | 19 comprobaciones aprobadas |
| Contratos | Parse YAML y resolución de referencias locales | 37 rutas planificadas conservadas; 18 implementadas; `actionText` aditivo explícito |
| Calidad de reportes | Lectura independiente `pypdf` y `openpyxl` | Archivos válidos; contexto, porcentaje, acción y evidencia sintética presentes; ninguna celda fórmula en el ejemplo |
| Paginación | Observación sintética extensa, PDF real y marcador final | Más de una página y texto final recuperado; sin truncamiento de ese caso |

`openpyxl` advirtió que aplicó un estilo predeterminado al abrir el XLSX; el archivo se abrió y los datos se recuperaron. Esto no se oculta como una ejecución sin advertencias. No se atribuye el resultado local al CI remoto futuro de esta rama.

## Flujo real comprobado

1. PostgreSQL desechable con migraciones productivas V1–V4 y repetibles, perfil Spring `demo`, usuarios opt-in y credenciales sintéticas generadas durante ejecución, no guardadas en Git.
2. Autenticación JWT real por API; crear organización sintética y evaluaciones de la norma 29110-5-1-2 con sus cuatro ítems DEMO.
3. Sin respuestas: 0 / NO_INICIADO. Todos los ítems NA: porcentaje nulo / SIN_ITEMS_APLICABLES. C/P/NC/NA: porcentaje y conteos recuperados de la API, con brechas P/NC.
4. Una acción de mejora y una evidencia de enlace se insertaron **por SQL como fixtures sintéticos** para probar las proyecciones de lectura/exportación de datos futuros. NO se afirma implementada su edición/API, que pertenece a Sebastián #16.
5. Exportar PDF y XLSX por HTTP; abrirlos con parsers distintos de las librerías generadoras y comparar contenidos. PDF largo conserva el marcador final en varias páginas.
6. Reiniciar el proceso backend, sin recrear la base: recuperar los mismos conteos/porcentaje. La persistencia no se infiere del estado React.
7. Navegador Chromium real: restaurar sesión con cookie/login API real, abrir /tablero, filtrar organización/norma, ver conteos y desglose por apartado/brechas, descargar un PDF real y recargar la página.
8. Comprobar escritorio 1440 px y móvil 390 px; sin desbordamiento de la página en el caso probado. La captura móvil final incluye el desglose y sus tablas con desplazamiento local.
9. Consultor: tablero accesible y sin botón de exportación; el backend rechaza exportación. Evaluador: las métricas/exportes ajenos son 403 y el historial/última evaluación se restringen a las propias. Administrador: lectura/exportación según rol.
10. HTTP real: 401 anónimo, 403 autorizado incorrecto, 400 formato/filtro inválido y 404 con URI `not-found`; no se observaron errores JS ni respuestas 500 en la fase instrumentada.

El login visual no se ejecutó en este flujo: se autenticó contra su endpoint real y el navegador recibió su cookie de sesión. No se afirma cobertura del formulario de login ni del resto de pantallas.

## Regresiones y revisión de evidencias

- Selectores de EvaluationsPage: los valores iniciales usan setters funcionales; no vuelven a cargar las tres listas al cambiar organización/norma. Regresión automatizada incluida.
- Desglose obsoleto: una prueba añadida centralmente reprodujo que, tras abrir una evaluación y fallar la siguiente, se seguían mostrando tablas de la anterior. Se limpiaron métricas/brechas al empezar la carga; RED y GREEN reales conservados en el directorio local de ejecución.
- Umbrales: se inspeccionaron los tests y se añadió una comprobación explícita del 1 % y del parcial de un solo ítem; se corrigió un comentario que decía 1 pero representaba otro porcentaje. Son ampliaciones de cobertura, no defectos de fórmula inventados.
- PDF y acentos: la regresión `pdfPreservesDecomposedSpanishAccentsAndSupportedPunctuation` falló con acentos descompuestos y puntuación WinAnsi. Se normaliza NFC y se comprueba soporte real de la fuente; conserva «Evaluación de la acción — revisión: 10 €». Los caracteres no soportados siguen sustituyéndose explícitamente.
- Navegación por rol: el enlace incondicional a `/evaluaciones` conducía a una pantalla no autorizada para administrador/consultor y prometía abrir una evaluación sin seleccionar su ID. Test RED reproducido; trabajador OpenCode corrigió el enlace a «Ir al listado de evaluaciones», solo con evaluación existente y permiso actual de `MODULOS`, sin ampliar roles. Prueba específica y suite central aprobadas.
- Reejecución final: 80 pruebas backend, 97 frontend y 19 comprobaciones reales aprobadas; captura móvil final inspeccionada visualmente, incluido desglose/brechas y desplazamiento local de tablas. El lint conserva 13 advertencias.
- El primer harness de navegador falló por suponer que un filtro de norma se conserva después de recargar. La aplicación vuelve correctamente al conjunto de normas; se corrigió la expectativa del harness. No se presenta como defecto de producción ni como fallo inicial de una funcionalidad después corregida.
- El informe inicial de un trabajador llamó regresión a una expectativa de conteo equivocada (evaluados aplicables). Se contrastó con C+P+NC: era el test, no un defecto demostrado del servicio. No se incorpora como defecto real.

## Evidencia versionada

- [Resultado de aceptación](evidence/s3-erick/acceptance.json).
- [Tablero escritorio](evidence/s3-erick/tablero-desktop.png).
- [Tablero móvil](evidence/s3-erick/tablero-mobile.png).
- [PDF de ejemplo sintético generado por el sistema](evidence/s3-erick/evaluacion-sintetica.pdf).
- [XLSX de ejemplo sintético generado por el sistema](evidence/s3-erick/evaluacion-sintetica.xlsx).
- [PDF de prueba de paginación](evidence/s3-erick/paginacion-sintetica.pdf).

Logs locales completos, RED/GREEN y salidas: `/home/erickobando/.hermes/cache/scratch/iso-s3-erick/`. No se versionan los logs de arranque, cookies, tokens, contraseñas ni detalles efímeros de conexión.

## Repetición

Desde la raíz del checkout, con JDK 21 en JAVA_HOME, Docker accesible y backend empaquetado (`cd backend && ./mvnw -B verify`):

    python -m venv "$HOME/.hermes/cache/scratch/isoguia-qa-venv"
    "$HOME/.hermes/cache/scratch/isoguia-qa-venv/bin/pip" install playwright requests pypdf openpyxl
    "$HOME/.hermes/cache/scratch/isoguia-qa-venv/bin/python" -m playwright install chromium
    "$HOME/.hermes/cache/scratch/isoguia-qa-venv/bin/python" tests/e2e/erick_phase_e.py

Requiere `npm ci` en frontend. ISOGUIA_QA_DIR permite elegir la carpeta de evidencia; por defecto usa un subdirectorio de scratch del usuario. El harness crea un contenedor PostgreSQL con nombre aleatorio, arranca sus propios procesos en puertos libres y los elimina al terminar. No toca contenedores existentes. El script versionado, no solo un borrador absoluto, también se ejecutó con resultado aprobado.

## Límites pendientes

- Checklists actuales sintéticos/NO NORMATIVOS, no cobertura completa de las catorce partes ni certificación ISO.
- Edición de evidencias/acciones, ficha completa/historial congelado y administración se integran con #16/#15/#23; después se regeneran reportes/manuales sobre candidato final.
- PDF usa caracteres Helvetica/WinAnsi; caracteres no latinos no soportados se sustituyen por `?`. No se declara soporte Unicode completo.
- La tendencia recalcula sobre ítems activos actuales; no representa todavía snapshots inmutables de evaluaciones cerradas.
- Se midió latencia local de checklist como diagnóstico, no RNF-04 literal en equipo de laboratorio con ficha terminada; ese criterio permanece pendiente.
- Instalación en equipo distinto, documentos finales APA/PDF, demostración y aceptación académica siguen pendientes.
- Dependencias PDFBox/POI están fijadas y se resolvieron en Maven; no se declara una auditoría de vulnerabilidades de dependencias realizada en esta fase.

Relevo operativo: [SPRINT-3-RELEVO](../coordination/SPRINT-3-RELEVO.md). Otro integrante debe revisar el PR de Erick; solo después del CI y merge puede anunciarse habilitada la entrega integral siguiente.
