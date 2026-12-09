export type GrupoBibliotecaId =
  | 'VISION_GENERAL'
  | 'PERFIL'
  | 'EVALUACION_CERTIFICACION'
  | 'GUIA'

export type TipoAcceso = 'GRATUITO' | 'PAGO' | 'VERIFICAR'

export interface GrupoBiblioteca {
  id: GrupoBibliotecaId
  nombre: string
  descripcion: string
  numero: string
}

export interface ParteBiblioteca {
  codigo: string
  titulo: string
  grupo: GrupoBibliotecaId
  edicion: string
  acceso: TipoAcceso
  urlOficial: string
  resumen: string
  palabrasClave: string[]
}

export const GRUPOS_BIBLIOTECA: GrupoBiblioteca[] = [
  {
    id: 'VISION_GENERAL',
    numero: '01',
    nombre: 'Visión general',
    descripcion: 'Punto de entrada a la familia: propósito, alcance y vocabulario común.',
  },
  {
    id: 'PERFIL',
    numero: '02',
    nombre: 'Perfiles',
    descripcion: 'Marco, taxonomía y especificaciones que definen los perfiles de la familia.',
  },
  {
    id: 'EVALUACION_CERTIFICACION',
    numero: '03',
    nombre: 'Evaluación y certificación',
    descripcion: 'Guías para evaluar procesos y esquemas de conformidad.',
  },
  {
    id: 'GUIA',
    numero: '04',
    nombre: 'Guías',
    descripcion: 'Guías de gestión, ingeniería, servicios, agilidad y sistemas.',
  },
]

export const PARTES_BIBLIOTECA: ParteBiblioteca[] = [
  {
    codigo: '29110-1-1',
    titulo: 'Visión general',
    grupo: 'VISION_GENERAL',
    edicion: '2024',
    acceso: 'GRATUITO',
    urlOficial: 'https://www.iso.org/standard/85337.html',
    resumen:
      'Introduce el propósito, el alcance y la estructura de la familia ISO/IEC 29110 para orientar su lectura.',
    palabrasClave: ['introducción', 'familia', 'alcance', 'estructura'],
  },
  {
    codigo: '29110-1-2',
    titulo: 'Vocabulario',
    grupo: 'VISION_GENERAL',
    edicion: '2024',
    acceso: 'GRATUITO',
    urlOficial: 'https://www.iso.org/standard/85338.html',
    resumen:
      'Reúne los términos y definiciones comunes que se utilizan en las demás partes de la familia.',
    palabrasClave: ['términos', 'definiciones', 'glosario', 'vocabulario'],
  },
  {
    codigo: '29110-2-1',
    titulo: 'Marco y taxonomía de perfiles',
    grupo: 'PERFIL',
    edicion: '2015',
    acceso: 'PAGO',
    urlOficial: 'https://www.iso.org/standard/62712.html',
    resumen:
      'Explica el marco conceptual y la taxonomía que organiza los perfiles de la familia.',
    palabrasClave: ['perfiles', 'taxonomía', 'marco', 'clasificación'],
  },
  {
    codigo: '29110-3-1',
    titulo: 'Guía de evaluación',
    grupo: 'EVALUACION_CERTIFICACION',
    edicion: '2020',
    acceso: 'PAGO',
    urlOficial: 'https://www.iso.org/standard/71951.html',
    resumen:
      'Orienta la evaluación de procesos para determinar el nivel de cumplimiento de una organización.',
    palabrasClave: ['evaluación', 'procesos', 'cumplimiento', 'madurez'],
  },
  {
    codigo: '29110-3-2',
    titulo: 'Esquema de certificación de conformidad',
    grupo: 'EVALUACION_CERTIFICACION',
    edicion: '2018 + Amd 1:2025',
    acceso: 'PAGO',
    urlOficial: 'https://www.iso.org/standard/62732.html',
    resumen:
      'Describe el esquema de certificación de conformidad asociado a los perfiles de la familia.',
    palabrasClave: ['certificación', 'conformidad', 'auditoría', 'esquema'],
  },
  {
    codigo: '29110-4-1',
    titulo: 'Especificaciones de perfiles de software',
    grupo: 'PERFIL',
    edicion: '2018',
    acceso: 'PAGO',
    urlOficial: 'https://www.iso.org/standard/67223.html',
    resumen:
      'Define las especificaciones del grupo de perfiles genéricos para el desarrollo de software.',
    palabrasClave: ['perfiles', 'software', 'especificaciones', 'genérico'],
  },
  {
    codigo: '29110-5-1-1',
    titulo: 'Guía del Perfil de Entrada',
    grupo: 'GUIA',
    edicion: '2012',
    acceso: 'VERIFICAR',
    urlOficial: 'https://www.iso.org/standard/60389.html',
    resumen:
      'Presenta la guía de gestión e ingeniería para equipos que adoptan el perfil de entrada.',
    palabrasClave: ['entrada', 'gestión', 'ingeniería', 'perfil'],
  },
  {
    codigo: '29110-5-1-2',
    titulo: 'Guía del Perfil Básico',
    grupo: 'GUIA',
    edicion: '2011',
    acceso: 'VERIFICAR',
    urlOficial: 'https://www.iso.org/standard/51153.html',
    resumen:
      'Presenta la guía de gestión e ingeniería para equipos que adoptan el perfil básico.',
    palabrasClave: ['básico', 'gestión', 'ingeniería', 'perfil'],
  },
  {
    codigo: '29110-5-1-3',
    titulo: 'Guía del Perfil Intermedio',
    grupo: 'GUIA',
    edicion: '2017',
    acceso: 'PAGO',
    urlOficial: 'https://www.iso.org/standard/69603.html',
    resumen:
      'Presenta la guía de gestión e ingeniería para equipos que adoptan el perfil intermedio.',
    palabrasClave: ['intermedio', 'gestión', 'ingeniería', 'perfil'],
  },
  {
    codigo: '29110-5-1-4',
    titulo: 'Guía del Perfil Avanzado',
    grupo: 'GUIA',
    edicion: '2018',
    acceso: 'PAGO',
    urlOficial: 'https://www.iso.org/standard/72898.html',
    resumen:
      'Presenta la guía de gestión e ingeniería para equipos que adoptan el perfil avanzado.',
    palabrasClave: ['avanzado', 'gestión', 'ingeniería', 'perfil'],
  },
  {
    codigo: '29110-5-3',
    titulo: 'Guía de prestación de servicios',
    grupo: 'GUIA',
    edicion: '2018',
    acceso: 'PAGO',
    urlOficial: 'https://www.iso.org/standard/69049.html',
    resumen:
      'Orienta la prestación de servicios dentro del marco de la familia ISO/IEC 29110.',
    palabrasClave: ['servicios', 'prestación', 'operación', 'soporte'],
  },
  {
    codigo: '29110-5-4',
    titulo: 'Guía de desarrollo ágil',
    grupo: 'GUIA',
    edicion: '2025',
    acceso: 'GRATUITO',
    urlOficial: 'https://www.iso.org/standard/82668.html',
    resumen:
      'Orienta la aplicación de prácticas de desarrollo ágil en el contexto de ISO/IEC 29110.',
    palabrasClave: ['ágil', 'desarrollo', 'iteración', 'equipo'],
  },
  {
    codigo: '29110-5-6-1',
    titulo: 'Guía de ingeniería de sistemas — Entrada',
    grupo: 'GUIA',
    edicion: '2015',
    acceso: 'GRATUITO',
    urlOficial: 'https://www.iso.org/standard/66342.html',
    resumen:
      'Presenta la guía de ingeniería de sistemas para el perfil de entrada.',
    palabrasClave: ['sistemas', 'ingeniería', 'entrada', 'perfil'],
  },
  {
    codigo: '29110-5-6-2',
    titulo: 'Guía de ingeniería de sistemas — Básico',
    grupo: 'GUIA',
    edicion: '2014',
    acceso: 'GRATUITO',
    urlOficial: 'https://www.iso.org/standard/63371.html',
    resumen:
      'Presenta la guía de ingeniería de sistemas para el perfil básico.',
    palabrasClave: ['sistemas', 'ingeniería', 'básico', 'perfil'],
  },
]

function normalizar(valor: string): string {
  return valor
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim()
}

export function obtenerGrupo(id: GrupoBibliotecaId): GrupoBiblioteca {
  return GRUPOS_BIBLIOTECA.find((grupo) => grupo.id === id) ?? GRUPOS_BIBLIOTECA[0]
}

export function partesDelGrupo(id: GrupoBibliotecaId): ParteBiblioteca[] {
  return PARTES_BIBLIOTECA.filter((parte) => parte.grupo === id)
}

export function obtenerParte(codigo: string): ParteBiblioteca | undefined {
  return PARTES_BIBLIOTECA.find((parte) => parte.codigo === codigo)
}

export function etiquetaAcceso(acceso: TipoAcceso): string {
  if (acceso === 'GRATUITO') return 'Acceso gratuito'
  if (acceso === 'PAGO') return 'Acceso de pago'
  return 'Verificar acceso'
}

export function buscarPartes(consulta: string): ParteBiblioteca[] {
  const termino = normalizar(consulta)
  if (!termino) return PARTES_BIBLIOTECA

  return PARTES_BIBLIOTECA.filter((parte) => {
    const grupo = obtenerGrupo(parte.grupo)
    const texto = normalizar(
      [
        parte.codigo,
        parte.titulo,
        parte.resumen,
        parte.edicion,
        parte.palabrasClave.join(' '),
        grupo.nombre,
        grupo.descripcion,
      ].join(' '),
    )
    return texto.includes(termino)
  })
}
