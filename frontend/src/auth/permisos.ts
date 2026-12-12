import type { Rol } from './authService'

export interface ModuloApp {
  ruta: string
  etiqueta: string
  modulos: string
  descripcion: string
  roles: Rol[]
}

const TODOS: Rol[] = ['ADMINISTRADOR', 'EVALUADOR', 'CONSULTOR']

// Según ARQ-01, sección 4.2. Si el equipo cambia un permiso, se cambia aquí.
export const MODULOS: ModuloApp[] = [
  {
    ruta: '/biblioteca',
    etiqueta: 'Biblioteca',
    modulos: 'M1, M2, M3',
    descripcion: 'Índice, buscador, fichas de cada norma y enlaces oficiales.',
    roles: TODOS,
  },
  {
    ruta: '/evaluaciones',
    etiqueta: 'Listas de verificación',
    modulos: 'M4',
    descripcion: 'Responder Cumple, Parcial, No cumple o No aplica con evidencias.',
    roles: ['EVALUADOR'],
  },
  {
    ruta: '/tablero',
    etiqueta: 'Tablero y reportes',
    modulos: 'M5, M6',
    descripcion: 'Porcentaje de cumplimiento, estados, brechas y exportación.',
    roles: TODOS,
  },
  {
    ruta: '/historial',
    etiqueta: 'Historial',
    modulos: 'M5',
    descripcion: 'Evaluaciones por organización, norma y fecha; comparación de resultados.',
    roles: TODOS,
  },
  {
    ruta: '/administracion',
    etiqueta: 'Administración',
    modulos: 'M7',
    descripcion: 'Gestión de normas, ítems y usuarios.',
    roles: ['ADMINISTRADOR'],
  },
]

export function modulosPermitidos(rol: Rol): ModuloApp[] {
  return MODULOS.filter((modulo) => modulo.roles.includes(rol))
}
