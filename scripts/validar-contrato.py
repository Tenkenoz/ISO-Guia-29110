#!/usr/bin/env python3
"""Valida los contratos OpenAPI versionados en docs/api.

Comprueba que cada documento se pueda parsear, que tenga los campos mínimos,
que todos los $ref locales resuelvan y que los operationId no se repitan.
No hace peticiones de red ni necesita un servidor.

Uso:
    python3 scripts/validar-contrato.py
"""

from __future__ import annotations

import sys
from pathlib import Path
from typing import Any

try:
    import yaml
except ImportError:  # pragma: no cover - mensaje útil en CI/local
    print("ERROR: falta PyYAML. Instala con 'python -m pip install pyyaml'.", file=sys.stderr)
    sys.exit(2)

RAIZ = Path(__file__).resolve().parents[1]
DOCS_API = RAIZ / "docs" / "api"


def resolver(documento: Any, referencia: str) -> Any:
    if not referencia.startswith("#/"):
        return None
    actual = documento
    for parte in referencia[2:].split("/"):
        if not isinstance(actual, dict) or parte not in actual:
            return None
        actual = actual[parte]
    return actual


def recorrer_refs(valor: Any, ruta: str = "$") -> list[tuple[str, str]]:
    encontrados: list[tuple[str, str]] = []
    if isinstance(valor, dict):
        for clave, hijo in valor.items():
            if clave == "$ref" and isinstance(hijo, str):
                encontrados.append((ruta, hijo))
            else:
                encontrados.extend(recorrer_refs(hijo, f"{ruta}.{clave}"))
    elif isinstance(valor, list):
        for indice, hijo in enumerate(valor):
            encontrados.extend(recorrer_refs(hijo, f"{ruta}[{indice}]"))
    return encontrados


def validar_documento(ruta: Path) -> list[str]:
    errores: list[str] = []
    try:
        documento = yaml.safe_load(ruta.read_text(encoding="utf-8"))
    except Exception as exc:  # noqa: BLE001 - se reporta el error real
        return [f"{ruta.name}: no se pudo parsear YAML: {exc}"]

    if not isinstance(documento, dict):
        return [f"{ruta.name}: el documento raíz debe ser un objeto"]

    if not str(documento.get("openapi", "")).startswith("3."):
        errores.append(f"{ruta.name}: falta openapi 3.x")
    if not isinstance(documento.get("info"), dict) or not documento["info"].get("title"):
        errores.append(f"{ruta.name}: falta info.title")
    rutas = documento.get("paths")
    if not isinstance(rutas, dict) or not rutas:
        errores.append(f"{ruta.name}: falta paths o está vacío")
        return errores

    for ubicacion, referencia in recorrer_refs(documento):
        if resolver(documento, referencia) is None:
            errores.append(f"{ruta.name}: $ref no resuelto en {ubicacion}: {referencia}")

    operaciones: dict[str, str] = {}
    for camino, operacion in rutas.items():
        if not isinstance(operacion, dict):
            continue
        for metodo, detalle in operacion.items():
            if metodo not in {"get", "post", "put", "patch", "delete", "head", "options"}:
                continue
            if not isinstance(detalle, dict):
                continue
            operation_id = detalle.get("operationId")
            if not operation_id:
                errores.append(f"{ruta.name}: {metodo.upper()} {camino} sin operationId")
            elif operation_id in operaciones:
                errores.append(
                    f"{ruta.name}: operationId duplicado {operation_id} "
                    f"({operaciones[operation_id]} y {metodo.upper()} {camino})"
                )
            else:
                operaciones[operation_id] = f"{metodo.upper()} {camino}"

    print(f"OK {ruta.name}: {len(rutas)} rutas, {len(operaciones)} operaciones")
    return errores


def main() -> int:
    if not DOCS_API.is_dir():
        print(f"ERROR: no existe {DOCS_API}", file=sys.stderr)
        return 1
    documentos = sorted(DOCS_API.glob("openapi*.yaml"))
    if not documentos:
        print("ERROR: no se encontraron documentos OpenAPI", file=sys.stderr)
        return 1

    errores: list[str] = []
    for ruta in documentos:
        errores.extend(validar_documento(ruta))

    if errores:
        print("\nErrores de contrato:", file=sys.stderr)
        for error in errores:
            print(f"- {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
