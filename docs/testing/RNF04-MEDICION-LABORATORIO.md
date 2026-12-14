# RNF-04 — Protocolo de medición en laboratorio

## Criterio

La ficha de una norma y su lista de verificación deben cargar en menos de **2 s**
en el equipo de laboratorio, usando el catálogo completo y la lista del Perfil
Básico. Como objetivo complementario del plan técnico, el p95 de las consultas API
de catálogo/checklist debe ser menor que **500 ms**.

La medición no se sustituye por una prueba HTTP local, una prueba unitaria ni una
estimación. Debe conservar el equipo, navegador, versión publicada, dataset y
repeticiones.

## Registro obligatorio

| Campo | Valor de la ejecución |
|---|---|
| Equipo/laboratorio | **Pendiente de registrar** |
| Sistema operativo y versión | **Pendiente de registrar** |
| CPU / RAM | **Pendiente de registrar** |
| Navegador y versión | **Pendiente de registrar** |
| Red y ubicación | **Pendiente de registrar** |
| URL frontend/backend | **Pendiente de registrar** |
| Commit desplegado | **Pendiente de registrar** |
| Dataset | 14 fichas; checklist normativo del Perfil Básico; datos sintéticos |
| Repeticiones | 30 en caliente + 10 en frío |
| Fecha y hora | **Pendiente de registrar** |

## Procedimiento reproducible

1. Confirmar que el despliegue contiene la migración de checklists normativos y
   que el catálogo muestra las 14 partes. No usar únicamente los cuatro ítems
   `DEMO-*`.
2. Abrir una ventana privada del navegador y registrar el tamaño de la ventana,
   zoom y conexión. No ejecutar otras aplicaciones pesadas durante la medición.
3. Medir diez cargas en frío de `/biblioteca/29110-5-1-2` y del flujo de
   checklist del Perfil Básico. Para cada repetición, cerrar la página, abrirla
   de nuevo y registrar desde el inicio de navegación hasta que la ficha/lista
   quede visible y estable.
4. Medir treinta cargas en caliente de las mismas pantallas, sin cerrar el
   navegador. Registrar cada tiempo en milisegundos.
5. Calcular mínimo, mediana (p50), p95 y máximo por pantalla. El p95 se obtiene
   ordenando las 30 muestras calientes y tomando la posición `ceil(0.95*n)`.
6. Registrar por separado las llamadas API de ficha y checklist. No mezclar
   tiempo de DNS, arranque de Render o descarga inicial del navegador con el
   tiempo de la interfaz sin explicarlo.
7. Repetir una vez después de reiniciar el navegador y conservar el resultado
   bruto (CSV/JSON), captura de la pantalla y versión del commit.

## Resultado

| Escenario | Muestras | p50 | p95 | Máximo | Límite | Estado |
|---|---:|---:|---:|---:|---:|---|
| Ficha de norma, frío | 10 | — | — | — | < 2000 ms | Pendiente |
| Checklist Perfil Básico, frío | 10 | — | — | — | < 2000 ms | Pendiente |
| Ficha de norma, caliente | 30 | — | — | — | < 2000 ms | Pendiente |
| Checklist Perfil Básico, caliente | 30 | — | — | — | < 2000 ms | Pendiente |
| API ficha | 30 | — | — | — | p95 < 500 ms | Pendiente |
| API checklist | 30 | — | — | — | p95 < 500 ms | Pendiente |

## Interpretación

Solo se puede marcar RNF-04 como **PASA** cuando el ambiente está identificado,
el dataset corresponde a la versión publicada y todos los p95 están bajo el
límite acordado. Si se ejecuta en otro equipo o con una lista demo, el resultado
se etiqueta como diagnóstico y no como validación de laboratorio.

Actualmente el repositorio conserva mediciones locales diagnósticas, pero no una
ejecución RNF-04 con equipo de laboratorio identificado. No se inventan tiempos,
repeticiones ni aceptación externa.


## Diagnóstico local ejecutado — no sustituye el laboratorio

Código80f0e2e, 2026-12-13T16:51:51.256531-05:00. Entorno:Linux-7.2.15-76070215-generic-x86_64-with-glibc2.39; CPU 13th Gen Intel(R) Core(TM) i7-13650HX; MemTotal:       15970128 kB; Chromium 160.0.8195.19. Vite, PostgreSQL16 y loopback local. Dataset:14 partes/78 ítems académicos,13 del Perfil Básico, respuestas sintéticas.

220 muestras:dos ciclos independientes de diez cargas frías y treinta calientes por pantalla, más treinta llamadas por API. Frío:contexto nuevo y caché HTTP deshabilitada; backend ya arrancado. Sesión preparada antes del cronómetro. Fin:contenido visible/13 ítems y dos frames. No es cold start de Render ni medición del texto completo ISO.

| Ciclo/escenario | n | mínimo ms | p50 ms | p95 ms | máximo ms |
|---|---:|---:|---:|---:|---:|
| ciclo1/ficha_frio | 10 | 437.33 | 470.26 | 572.43 | 572.43 |
| ciclo1/ficha_caliente | 30 | 132.79 | 150.03 | 172.77 | 444.10 |
| ciclo1/checklist_frio | 10 | 616.53 | 653.49 | 1479.65 | 1479.65 |
| ciclo1/checklist_caliente | 30 | 249.56 | 266.79 | 320.57 | 628.61 |
| ciclo2/ficha_frio | 10 | 438.50 | 466.40 | 537.91 | 537.91 |
| ciclo2/ficha_caliente | 30 | 99.61 | 149.84 | 183.65 | 492.87 |
| ciclo2/checklist_frio | 10 | 598.12 | 609.33 | 638.26 | 638.26 |
| ciclo2/checklist_caliente | 30 | 249.54 | 250.32 | 283.30 | 624.10 |
| ciclo1/api_ficha | 30 | 2.70 | 4.08 | 5.32 | 7.23 |
| ciclo1/api_checklist | 30 | 1.53 | 1.85 | 2.32 | 2.59 |

Datos brutos y capturas:docs/testing/evidence/s3-checklists/rnf04-muestras.csv y rnf04-diagnostico.json. Precisión metodológica:la primera muestra de cada grupo caliente abre un contexto sin navegación de precalentamiento excluida; puede incluir la carga inicial de recursos de ese contexto. No se elimina retrospectivamente esa muestra ni se presenta como caché plenamente precalentada.

Resultado:DIAGNÓSTICO LOCAL. Las casillas de laboratorio superiores no se rellenan con valores de este equipo.
