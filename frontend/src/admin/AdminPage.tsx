import { useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'
import { useAuth } from '../auth/useAuth'
import { AuditPanel } from './AuditPanel'
import { FamiliesPanel } from './FamiliesPanel'
import { StandardsPanel } from './StandardsPanel'
import { StructurePanel } from './StructurePanel'
import { UsersPanel } from './UsersPanel'
import './admin.css'

type Pestaña = 'usuarios' | 'familias' | 'normas' | 'estructura' | 'auditoria'

const PESTAÑAS: { id: Pestaña; etiqueta: string }[] = [
  { id: 'usuarios', etiqueta: 'Usuarios y roles' },
  { id: 'familias', etiqueta: 'Familias' },
  { id: 'normas', etiqueta: 'Normas' },
  { id: 'estructura', etiqueta: 'Apartados e ítems' },
  { id: 'auditoria', etiqueta: 'Auditoría' },
]

export function AdminPage() {
  const { sesion } = useAuth()
  const [pestana, setPestana] = useState<Pestaña>('usuarios')
  const botones = useRef<Partial<Record<Pestaña, HTMLButtonElement | null>>>({})

  function alTeclear(evento: KeyboardEvent<HTMLButtonElement>) {
    const indice = PESTAÑAS.findIndex((item) => item.id === pestana)
    let destino = indice
    if (evento.key === 'ArrowRight') destino = (indice + 1) % PESTAÑAS.length
    else if (evento.key === 'ArrowLeft') destino = (indice - 1 + PESTAÑAS.length) % PESTAÑAS.length
    else if (evento.key === 'Home') destino = 0
    else if (evento.key === 'End') destino = PESTAÑAS.length - 1
    else return
    evento.preventDefault()
    const siguiente = PESTAÑAS[destino]
    setPestana(siguiente.id)
    botones.current[siguiente.id]?.focus()
  }

  return (
    <div className="page">
      <section className="page-head">
        <div className="page-head-inner">
          <p className="eyebrow">Gestión del sistema</p>
          <h1 className="display-lg">Administración</h1>
          <p className="lead">
            Administra usuarios, roles, familias, normas, apartados e ítems desde la base de
            datos. La autorización se valida en el servidor para cada operación.
          </p>
          <div className="tag-row">
            <span className="badge-chip">RF-15 · M7</span>
            <span className="badge-chip">RBAC administrador</span>
            <span className="badge-chip">Auditoría básica</span>
            {sesion && <span className="badge-chip">{sesion.usuario.rol}</span>}
          </div>
        </div>
      </section>

      <section className="content-band">
        <nav className="admin-tabs" aria-label="Secciones de administración">
          <div role="tablist" aria-label="Secciones de administración" className="admin-tablist">
            {PESTAÑAS.map((item) => (
              <button
                key={item.id}
                type="button"
                role="tab"
                id={`admin-tab-${item.id}`}
                aria-selected={pestana === item.id}
                aria-controls={`admin-panel-${item.id}`}
                tabIndex={pestana === item.id ? 0 : -1}
                className={`admin-tab${pestana === item.id ? ' is-active' : ''}`}
                ref={(elemento) => {
                  botones.current[item.id] = elemento
                }}
                onClick={() => setPestana(item.id)}
                onKeyDown={alTeclear}
              >
                {item.etiqueta}
              </button>
            ))}
          </div>
        </nav>

        <div
          role="tabpanel"
          id={`admin-panel-${pestana}`}
          aria-labelledby={`admin-tab-${pestana}`}
          tabIndex={0}
          className="admin-tabpanel"
        >
          {pestana === 'usuarios' && <UsersPanel />}
          {pestana === 'familias' && <FamiliesPanel />}
          {pestana === 'normas' && <StandardsPanel />}
          {pestana === 'estructura' && <StructurePanel />}
          {pestana === 'auditoria' && <AuditPanel />}
        </div>
      </section>
    </div>
  )
}
