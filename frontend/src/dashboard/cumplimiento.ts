import type { ComplianceState } from './dashboardApi'

// Etiquetas y formato de cumplimiento compartidos por el tablero y el historial.
export const ETIQUETAS_ESTADO: Record<ComplianceState, string> = {
  NO_INICIADO: 'No iniciado',
  EN_INICIO: 'En inicio',
  EN_PROGRESO: 'En progreso',
  CASI_CONFORME: 'Casi conforme',
  CONFORME: 'Conforme',
  SIN_ITEMS_APLICABLES: 'Sin ítems aplicables',
}

export function estadoTexto(estado: ComplianceState | null): string {
  return estado ? ETIQUETAS_ESTADO[estado] : 'Sin evaluación'
}

/** Porcentaje con un decimal; el estado se asigna sobre el valor exacto en el servidor. */
export function porcentajeTexto(porcentaje: number | null, estado: ComplianceState | null): string {
  if (porcentaje === null || estado === 'SIN_ITEMS_APLICABLES') return 'Sin ítems aplicables'
  return `${porcentaje.toFixed(1)} %`
}

/** Convierte un día `yyyy-MM-dd` (ya calculado en hora de Ecuador) a `dd/MM/yyyy`. */
export function diaTexto(dia: string): string {
  const partes = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dia)
  return partes ? `${partes[3]}/${partes[2]}/${partes[1]}` : dia
}
