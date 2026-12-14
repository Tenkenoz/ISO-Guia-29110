# Registro de verificación de enlaces oficiales — ISO-Guía 29110

| Campo | Detalle |
|---|---|
| Requisitos | RF-04 (botón al documento oficial con tipo de acceso), RN-10 (enlaces verificados antes de cada entrega) |
| Caso | CP-02 / CP-15 (MATRIZ-DE-TRAZABILIDAD-PRUEBAS) |
| Responsable | Carlos Caiza |
| Herramienta | `scripts/verificar-enlaces-oficiales.sh` |
| Catálogo | CAT-01 §3 y §7 |

## Método

Desde la raíz del repositorio:

```bash
scripts/verificar-enlaces-oficiales.sh            # enlaces de la semilla R__02
```

Para verificar los enlaces que sirve una instalación (por ejemplo, después de cambios desde la
administración), se pasan desde la base (función `isoguia` del manual técnico MT-01 §4):

```bash
isoguia exec -T db psql -U isoguia -d isoguia -At -F '|' \
  -c "select codigo, enlace_oficial from norma where activo order by codigo" \
  | scripts/verificar-enlaces-oficiales.sh -
```

Criterios:

| Resultado | Condición | Acción |
|---|---|---|
| `OK` | HTTP 200 y el título de la ficha ISO contiene el código de la parte | Ninguna |
| `TITULO_DISTINTO` | HTTP 200, pero la ficha corresponde a otra norma | Corregir el enlace en R__02 y registrar defecto |
| `ROTO` | HTTP 404 o 410 | Buscar la ficha vigente, corregir y registrar defecto |
| `NO_CONCLUYENTE` | La protección anti-bots de iso.org respondió 403 en todos los intentos | Abrir el enlace en un navegador y anotar el resultado manual |
| `ERROR_<código>` | Otro estado HTTP o fallo de red | Repetir; si persiste, revisar manualmente |

El estado ISO (`Published`, `Withdrawn`) se registra para vigilar la vigencia de las ediciones
de la Tabla 6 (CAT-01 §5); un estado `Withdrawn` no es un fallo del enlace.

## Ejecución 1 — 9 de diciembre de 2026

| Campo | Valor |
|---|---|
| Fecha | 9 de diciembre de 2026, 13:24 (UTC−5) |
| Ejecutor | Carlos Caiza |
| Fuente de enlaces | Semilla `R__02_catalogo_iso29110.sql` (rama `feature/carlos-standard-detail-links`) |
| Resultado | 14 de 14 `OK`; sin fallos ni resultados no concluyentes. Código de salida 0. |

| Código | Enlace | HTTP | Intentos | Estado ISO | Resultado |
|---|---|---|---|---|---|
| 29110-1-1 | https://www.iso.org/standard/85337.html | 200 | 2 | Published | OK |
| 29110-1-2 | https://www.iso.org/standard/85338.html | 200 | 1 | Published | OK |
| 29110-2-1 | https://www.iso.org/standard/62712.html | 200 | 1 | Published | OK |
| 29110-3-1 | https://www.iso.org/standard/71951.html | 200 | 1 | Published | OK |
| 29110-3-2 | https://www.iso.org/standard/62732.html | 200 | 1 | Published | OK |
| 29110-4-1 | https://www.iso.org/standard/67223.html | 200 | 1 | Published | OK |
| 29110-5-1-1 | https://www.iso.org/standard/60389.html | 200 | 1 | Withdrawn | OK |
| 29110-5-1-2 | https://www.iso.org/standard/51153.html | 200 | 1 | Withdrawn | OK |
| 29110-5-1-3 | https://www.iso.org/standard/69603.html | 200 | 1 | Published | OK |
| 29110-5-1-4 | https://www.iso.org/standard/72898.html | 200 | 1 | Published | OK |
| 29110-5-3 | https://www.iso.org/standard/69049.html | 200 | 2 | Published | OK |
| 29110-5-4 | https://www.iso.org/standard/82668.html | 200 | 1 | Published | OK |
| 29110-5-6-1 | https://www.iso.org/standard/66342.html | 200 | 1 | Published | OK |
| 29110-5-6-2 | https://www.iso.org/standard/63371.html | 200 | 1 | Published | OK |

Observaciones:

- 29110-1-1 y 29110-5-3 necesitaron un segundo intento porque el sitio respondió 403 al primero;
  por eso el script reintenta antes de concluir.
- 29110-5-1-1 y 29110-5-1-2 están retiradas en el catálogo ISO; se conservan por exigirlas la
  Tabla 6 y su tipo de acceso es `GRATUITO` por su distribución pública sin costo (CAT-01 §5 y §6).
- Prueba negativa del script en la misma fecha: un enlace de otra norma se informó como
  `TITULO_DISTINTO` y una URL inexistente como `ROTO`, con código de salida 1.

## Próximas ejecuciones

Repetir antes de cada entrega y después de cualquier cambio de enlaces, agregando una sección
`Ejecución N` con fecha, ejecutor, fuente de enlaces, resultado y observaciones. Si cambia un
enlace o su estado, actualizar `R__02_catalogo_iso29110.sql` (incluida `fuente_verificada_en`) y CAT-01.
