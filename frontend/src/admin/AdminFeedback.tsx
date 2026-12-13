import type { ReactNode } from 'react'

export function Aviso({ tipo, children }: { tipo: 'exito' | 'error' | 'info'; children: ReactNode }) {
  const clase = tipo === 'exito' ? 'org-notice org-notice-success' : tipo === 'error' ? 'org-notice org-notice-error' : 'org-notice'
  return (
    <p role={tipo === 'error' ? 'alert' : 'status'} className={clase}>
      {children}
    </p>
  )
}

export function ErrorCampo({ id, children }: { id: string; children: ReactNode }) {
  return (
    <p role="alert" className="field-error" id={id}>
      {children}
    </p>
  )
}

export function EstadoVacio({ titulo, children }: { titulo: string; children: ReactNode }) {
  return (
    <div className="empty-state admin-empty">
      <p className="eyebrow">Sin registros</p>
      <h3 className="display-sm">{titulo}</h3>
      <p>{children}</p>
    </div>
  )
}

export function Cargando({ children }: { children: ReactNode }) {
  return (
    <p role="status" className="org-loading">
      <span className="loading-dot" aria-hidden="true" />
      {children}
    </p>
  )
}
