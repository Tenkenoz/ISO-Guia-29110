#!/usr/bin/env bash
# Verificación real de despliegue: salud, SPA, login y RBAC administrativo.
# No imprime contraseñas ni tokens. Requiere curl y python3.
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${ENV_FILE:-$RAIZ/deploy/.env}"
if [[ -f "$ENV_FILE" ]]; then
  set -a
  # shellcheck disable=SC1090
  . "$ENV_FILE"
  set +a
fi

BACKEND_PORT="${BACKEND_PORT:-8080}"
FRONTEND_PORT="${FRONTEND_PORT:-5173}"
BACKEND_URL="http://127.0.0.1:${BACKEND_PORT}"
FRONTEND_URL="http://127.0.0.1:${FRONTEND_PORT}"
FALLOS=0
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

ok() { printf 'OK   %s\n' "$1"; }
mal() { printf 'FALLO %s\n' "$1" >&2; FALLOS=$((FALLOS + 1)); }
info() { printf 'INFO %s\n' "$1"; }

estado() {
  curl -sS -o "$TMP/cuerpo" -w '%{http_code}' "$@" || true
}

# 1. Salud del backend.
codigo="$(estado "$BACKEND_URL/actuator/health")"
if [[ "$codigo" == "200" ]] && python3 -c 'import json,sys; d=json.load(open(sys.argv[1])); sys.exit(0 if d.get("status")=="UP" else 1)' "$TMP/cuerpo" 2>/dev/null; then
  ok "backend /actuator/health = UP"
else
  mal "backend /actuator/health no respondió UP (HTTP $codigo)"
fi

# 2. Frontend y fallback SPA en ruta profunda.
codigo="$(estado "$FRONTEND_URL/")"
if [[ "$codigo" == "200" ]] && grep -q '<div id="root">' "$TMP/cuerpo"; then
  ok "frontend sirve el documento SPA"
else
  mal "frontend no respondió el documento esperado (HTTP $codigo)"
fi
codigo="$(estado "$FRONTEND_URL/administracion")"
if [[ "$codigo" == "200" ]] && grep -q '<div id="root">' "$TMP/cuerpo"; then
  ok "fallback SPA funciona en /administracion (recarga sin 404)"
else
  mal "fallback SPA falló en /administracion (HTTP $codigo)"
fi

# 3. RBAC anónimo.
codigo="$(estado "$BACKEND_URL/api/v1/admin/users")"
if [[ "$codigo" == "401" ]]; then
  ok "anónimo en /admin/users devuelve 401"
else
  mal "anónimo en /admin/users devolvió HTTP $codigo (se esperaba 401)"
fi

# 4. Flujo autenticado solo si la demo opt-in está habilitada.
if [[ "${AUTH_DEMO_ENABLED:-false}" == "true" ]]; then
  if [[ -z "${AUTH_DEMO_PASSWORD:-}" ]]; then
    mal "AUTH_DEMO_ENABLED=true pero AUTH_DEMO_PASSWORD está vacío"
  else
    login() {
      curl -sS -X POST "$BACKEND_URL/api/v1/auth/login" \
        -H 'Content-Type: application/json' \
        -d "{\"email\":\"$1\",\"password\":\"$2\"}"
    }

    if token="$(login "admin@demo.local" "$AUTH_DEMO_PASSWORD" | python3 -c 'import json,sys; print(json.load(sys.stdin).get("accessToken",""))' 2>/dev/null)" && [[ -n "$token" ]]; then
      ok "login real del administrador de demostración"
    else
      token=""
      mal "no se pudo iniciar sesión como admin@demo.local"
    fi

    if [[ -n "$token" ]]; then
      codigo="$(estado -H "Authorization: Bearer $token" "$BACKEND_URL/api/v1/auth/me")"
      if [[ "$codigo" == "200" ]] && python3 -c 'import json,sys; d=json.load(open(sys.argv[1])); sys.exit(0 if d.get("role")=="ADMINISTRADOR" else 1)' "$TMP/cuerpo" 2>/dev/null; then
        ok "/auth/me devuelve rol ADMINISTRADOR"
      else
        mal "/auth/me no devolvió el rol esperado (HTTP $codigo)"
      fi

      codigo="$(estado -H "Authorization: Bearer $token" "$BACKEND_URL/api/v1/admin/users?size=1")"
      if [[ "$codigo" == "200" ]] && python3 -c 'import json,sys; d=json.load(open(sys.argv[1])); sys.exit(0 if "content" in d else 1)' "$TMP/cuerpo" 2>/dev/null; then
        ok "administrador consulta /admin/users"
      else
        mal "administrador no pudo consultar /admin/users (HTTP $codigo)"
      fi

      codigo="$(estado "$BACKEND_URL/api/v1/standards?size=1")"
      if [[ "$codigo" == "200" ]]; then
        ok "catálogo público responde con sesión activa"
      else
        mal "catálogo público devolvió HTTP $codigo"
      fi

      if token_eval="$(login "evaluador@demo.local" "$AUTH_DEMO_PASSWORD" | python3 -c 'import json,sys; print(json.load(sys.stdin).get("accessToken",""))' 2>/dev/null)" && [[ -n "$token_eval" ]]; then
        codigo="$(estado -H "Authorization: Bearer $token_eval" "$BACKEND_URL/api/v1/admin/users")"
        if [[ "$codigo" == "403" ]]; then
          ok "evaluador recibe 403 en /admin/users"
        else
          mal "evaluador recibió HTTP $codigo en /admin/users (se esperaba 403)"
        fi
      else
        mal "no se pudo iniciar sesión como evaluador@demo.local"
      fi
    fi
  fi
else
  info "AUTH_DEMO_ENABLED no está activo: se omitió el flujo de login de demostración."
fi

if [[ "$FALLOS" -gt 0 ]]; then
  printf '\n%d comprobación(es) fallaron.\n' "$FALLOS" >&2
  exit 1
fi
printf '\nTodas las comprobaciones disponibles pasaron.\n'
