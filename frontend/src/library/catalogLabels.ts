// Etiquetas en español de los valores del contrato del catálogo (openapi.yaml, CAT-01 §8.1).

export const documentTypeLabels: Record<string, string> = {
  VISION_GENERAL: 'Visión general',
  PERFIL: 'Perfil',
  EVALUACION_CERTIFICACION: 'Evaluación y certificación',
  GUIA: 'Guía',
}

export const accessTypeLabels: Record<string, string> = {
  GRATUITO: 'Acceso gratuito',
  PAGO: 'Acceso de pago',
  INSTITUCIONAL: 'Acceso institucional',
  VERIFICAR: 'Acceso por verificar',
}

export const accessTypeHints: Record<string, string> = {
  GRATUITO: 'El documento se descarga sin costo desde el sitio oficial.',
  PAGO: 'El documento completo se adquiere en el sitio oficial.',
  INSTITUCIONAL: 'El documento se consulta con una suscripción institucional.',
  VERIFICAR: 'Confirma en el sitio oficial si el documento es gratuito o de pago.',
}

export const sourceStatusLabels: Record<string, string> = {
  VERIFICADO: 'Fuente verificada',
  PENDIENTE: 'Fuente pendiente de verificación',
  NO_DISPONIBLE: 'Fuente no disponible',
}

// Formas directas (relación saliente) e inversas (relación entrante) de CAT-01 §8.1.
export const relationTypeLabels: Record<string, string> = {
  COMPLEMENTA: 'Complementa a',
  COMPLEMENTADA_POR: 'Complementada por',
  SE_BASA_EN: 'Se basa en',
  BASE_DE: 'Es base de',
  GUIA_DE: 'Es guía de',
  GUIADA_POR: 'Guiada por',
  AMPLIA: 'Amplía',
  AMPLIADA_POR: 'Ampliada por',
  EVALUA: 'Evalúa',
  EVALUADA_POR: 'Evaluada por',
  CERTIFICA: 'Certifica',
  CERTIFICADA_POR: 'Certificada por',
}

export function etiqueta(labels: Record<string, string>, valor: string | null | undefined): string {
  if (!valor) return 'No disponible'
  return labels[valor] ?? valor
}
