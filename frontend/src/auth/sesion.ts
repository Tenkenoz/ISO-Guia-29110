const CLAVE_SESION_ANTIGUA = 'iso-guia-sesion'
const CLAVE_CIERRE_LOCAL = 'iso-guia-cierre-local'

// Elimina restos del login demo anterior. Nunca se leen ni se confían: el
// access token real vive solo en memoria y la sesión se restaura con cookie.
export function descartarSesionPersistida(): void {
  for (const almacen of [sessionStorage, localStorage]) {
    try {
      almacen.removeItem(CLAVE_SESION_ANTIGUA)
    } catch {
      // El navegador puede bloquear el acceso al almacenamiento.
    }
  }
}

// Marca que el cierre fue solo local (sin confirmación de revocación remota).
// No es un token: solo impide que una recarga restaure en silencio la cookie.
export function marcarCierreLocalNoConfirmado(): void {
  try {
    sessionStorage.setItem(CLAVE_CIERRE_LOCAL, '1')
  } catch {
    // Si el almacenamiento está bloqueado, no se puede persistir el aviso.
  }
}

export function limpiarCierreLocalNoConfirmado(): void {
  try {
    sessionStorage.removeItem(CLAVE_CIERRE_LOCAL)
  } catch {
    // El navegador puede bloquear el acceso al almacenamiento.
  }
}

export function cierreLocalNoConfirmadoPendiente(): boolean {
  try {
    return sessionStorage.getItem(CLAVE_CIERRE_LOCAL) === '1'
  } catch {
    return false
  }
}
