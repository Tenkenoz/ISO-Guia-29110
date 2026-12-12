// Fechas visibles para el usuario: siempre en hora de Ecuador y con formato dd/MM/yyyy HH:mm.
// La API y la base de datos guardan instantes en UTC; la conversión se hace solo al mostrar.
export const ZONA_HORARIA = 'America/Guayaquil'

const formato = new Intl.DateTimeFormat('es-EC', {
  timeZone: ZONA_HORARIA,
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
})

/** Devuelve `dd/MM/yyyy HH:mm` en hora de Ecuador, o `null` si el valor no es una fecha válida. */
export function formatFechaHora(instante: string | null | undefined): string | null {
  if (!instante) return null
  const fecha = new Date(instante)
  if (Number.isNaN(fecha.getTime())) return null
  const partes = Object.fromEntries(formato.formatToParts(fecha).map((parte) => [parte.type, parte.value]))
  return `${partes.day}/${partes.month}/${partes.year} ${partes.hour}:${partes.minute}`
}
