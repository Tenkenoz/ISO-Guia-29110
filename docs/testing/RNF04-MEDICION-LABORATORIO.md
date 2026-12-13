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
