import { useEffect, useState } from 'react'
import { listAudit, mensajeDeError } from './adminApi'
import type { AuditEntry } from './adminApi'
import { Aviso, Cargando, EstadoVacio } from './AdminFeedback'
import { fechaVisible } from './adminFormat'

export function AuditPanel() {
  const [entradas, setEntradas] = useState<AuditEntry[]>([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let activo = true
    setCargando(true)
    setError('')
    void listAudit(100)
      .then((datos) => {
        if (!activo) return
        setEntradas(datos)
        setCargando(false)
      })
      .catch((err: unknown) => {
        if (!activo) return
        setError(mensajeDeError(err))
        setCargando(false)
      })
    return () => {
      activo = false
    }
  }, [])

  return (
    <div className="admin-panel">
      <section className="admin-list" aria-labelledby="admin-audit-title">
        <div className="admin-list-head">
          <div>
            <p className="eyebrow">Trazabilidad</p>
            <h2 id="admin-audit-title" className="display-sm">
              Auditoría de cambios
            </h2>
          </div>
          <span className="badge-chip">{entradas.length} eventos recientes</span>
        </div>
        <p className="admin-help">
          Registra el actor, la acción y el recurso. No guarda contraseñas, tokens ni el
          contenido completo de los campos editados.
        </p>

        {cargando && <Cargando>Cargando auditoría…</Cargando>}
        {error && <Aviso tipo="error">{error}</Aviso>}
        {!cargando && !error && entradas.length === 0 && (
          <EstadoVacio titulo="Aún no hay cambios registrados.">
            Crea o edita contenido para que aparezcan eventos de auditoría.
          </EstadoVacio>
        )}

        {!cargando && !error && entradas.length > 0 && (
          <div className="table-scroll">
            <table className="data-table">
              <caption>Últimos eventos administrativos</caption>
              <thead>
                <tr>
                  <th scope="col">Fecha</th>
                  <th scope="col">Actor</th>
                  <th scope="col">Acción</th>
                  <th scope="col">Recurso</th>
                  <th scope="col">Detalle</th>
                </tr>
              </thead>
              <tbody>
                {entradas.map((entrada) => (
                  <tr key={entrada.id}>
                    <td>{fechaVisible(entrada.createdAt)}</td>
                    <td>{entrada.actorName ?? `Usuario ${entrada.actorId}`}</td>
                    <td>
                      <span className="badge-chip">{entrada.action}</span>
                    </td>
                    <td>
                      {entrada.resource}
                      {entrada.resourceId ? ` #${entrada.resourceId}` : ''}
                    </td>
                    <td className="admin-cell-wrap">{entrada.summary}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  )
}
