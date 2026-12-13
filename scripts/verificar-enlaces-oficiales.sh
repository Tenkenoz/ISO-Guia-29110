#!/usr/bin/env bash
# Verifica los enlaces oficiales del catálogo (RF-04, RN-10) y genera el registro en Markdown.
#
# Uso, desde la raíz del repositorio:
#   scripts/verificar-enlaces-oficiales.sh                 # enlaces de la semilla R__02
#   isoguia exec -T db psql -U isoguia -d isoguia -At -F '|' \
#     -c "select codigo, enlace_oficial from norma where activo order by codigo" \
#     | scripts/verificar-enlaces-oficiales.sh -           # enlaces de una instalación
#
# Resultado por enlace:
#   OK              HTTP 200 y el título de la ficha ISO contiene el código esperado.
#   TITULO_DISTINTO HTTP 200, pero la ficha corresponde a otra norma.
#   ROTO            HTTP 404 o 410.
#   NO_CONCLUYENTE  La protección anti-bots del sitio respondió 403 en todos los intentos;
#                   revisar manualmente en un navegador antes de marcarlo como roto.
#   ERROR_<código>  Otro estado HTTP o fallo de red (000).
# Código de salida: 0 todo OK; 1 hay ROTO, TITULO_DISTINTO o ERROR; 2 solo hay NO_CONCLUYENTE.
# Requiere bash, curl, grep y sed (Linux, macOS, WSL o Git Bash).

set -uo pipefail

SEMILLA="backend/src/main/resources/db/migration/R__02_catalogo_iso29110.sql"
AGENTE="Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36"
INTENTOS="${INTENTOS:-4}"

leer_semilla() {
  # Cada fila de la semilla contiene el código y, más abajo, su enlace oficial.
  grep -oE "'29110-[0-9-]+'|'https://www\.iso\.org/standard/[0-9]+\.html'" "$SEMILLA" \
    | tr -d "'" | paste -d '|' - -
}

if [[ "${1:-}" == "-" ]]; then
  ENTRADA="$(cat)"
else
  [[ -f "$SEMILLA" ]] || { echo "Ejecutar desde la raíz del repositorio (falta $SEMILLA)." >&2; exit 1; }
  ENTRADA="$(leer_semilla)"
fi

TEMPORAL="$(mktemp)"
trap 'rm -f "$TEMPORAL"' EXIT

fallos=0
dudosos=0
total=0

echo "Verificación de enlaces oficiales — $(date '+%Y-%m-%d %H:%M %Z')"
echo
echo "| Código | Enlace | HTTP | Intentos | Estado ISO | Resultado |"
echo "|---|---|---|---|---|---|"

while IFS='|' read -r codigo enlace; do
  [[ -z "${codigo// }" || -z "${enlace// }" ]] && continue
  total=$((total + 1))
  http="000"
  intento=0
  while (( intento < INTENTOS )); do
    intento=$((intento + 1))
    http="$(curl -s -L --max-time 30 -o "$TEMPORAL" -w '%{http_code}' \
      -A "$AGENTE" -H 'Accept: text/html' -H 'Accept-Language: en-US,en;q=0.9' "$enlace" || true)"
    [[ "$http" == "403" ]] || break
    sleep $((intento * 3))
  done

  titulo="$(sed -n 's:.*<title>[[:space:]]*\([^<]*\)</title>.*:\1:p' "$TEMPORAL" | head -n 1)"
  estado_iso="$(grep -o 'entry-label">Status</div>&nbsp;:&nbsp;<span>[^<]*' "$TEMPORAL" \
    | sed 's/.*<span>//' | head -n 1)"

  case "$http" in
    200)
      if [[ "$titulo" == *"${codigo}:"* ]]; then
        resultado="OK"
      else
        resultado="TITULO_DISTINTO"; fallos=$((fallos + 1))
      fi ;;
    404|410) resultado="ROTO"; fallos=$((fallos + 1)) ;;
    403) resultado="NO_CONCLUYENTE"; dudosos=$((dudosos + 1)) ;;
    *) resultado="ERROR_${http}"; fallos=$((fallos + 1)) ;;
  esac

  echo "| ${codigo} | ${enlace} | ${http} | ${intento} | ${estado_iso:-—} | ${resultado} |"
  sleep 1
done <<< "$ENTRADA"

echo
echo "Total: ${total}. Fallos: ${fallos}. No concluyentes: ${dudosos}."

if (( fallos > 0 )); then exit 1; fi
if (( dudosos > 0 )); then exit 2; fi
exit 0
