import type { Sesion } from './authService'

// Valida datos no confiables del navegador; no autentica ni verifica un JWT.
export function esSesion(valor: unknown): valor is Sesion {
  if (typeof valor !== 'object' || valor === null) return false
  const { token, usuario } = valor as Record<string, unknown>
  if (typeof token !== 'string' || !token.trim()) return false
  if (typeof usuario !== 'object' || usuario === null) return false
  const { nombre, correo, rol } = usuario as Record<string, unknown>
  return typeof nombre === 'string' && nombre.trim().length > 0
    && typeof correo === 'string' && correo.trim().length > 0
    && (rol === 'ADMINISTRADOR' || rol === 'EVALUADOR' || rol === 'CONSULTOR')
}
