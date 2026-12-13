import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import {
  ACCESS_TYPES,
  DOCUMENT_TYPES,
  SOURCE_STATUSES,
  createStandard,
  deactivateStandard,
  getStandard,
  listFamilies,
  listStandards,
  mensajeDeError,
  updateStandard,
} from './adminApi'
import type {
  AccessType,
  DocumentType,
  Family,
  SourceStatus,
  Standard,
} from './adminApi'
import { Aviso, Cargando, ErrorCampo, EstadoVacio } from './AdminFeedback'

interface FormularioNorma {
  familyId: string
  code: string
  title: string
  edition: string
  documentType: DocumentType
  audience: string
  purpose: string
  introduction: string
  contentSummary: string
  officialUrl: string
  accessType: AccessType
  sourceCitation: string
  sourceStatus: SourceStatus
  sourceVerifiedAt: string
  sortOrder: string
  active: boolean
}

const FORMULARIO_VACIO: FormularioNorma = {
  familyId: '',
  code: '',
  title: '',
  edition: '',
  documentType: 'GUIA',
  audience: '',
  purpose: '',
  introduction: '',
  contentSummary: '',
  officialUrl: '',
  accessType: 'VERIFICAR',
  sourceCitation: '',
  sourceStatus: 'PENDIENTE',
  sourceVerifiedAt: '',
  sortOrder: '0',
  active: true,
}

function validar(formulario: FormularioNorma): Record<string, string> {
  const errores: Record<string, string> = {}
  if (!formulario.familyId) errores.familyId = 'Selecciona una familia.'
  if (!formulario.code.trim()) errores.code = 'El código es obligatorio.'
  if (!formulario.title.trim()) errores.title = 'El título es obligatorio.'
  if (!formulario.edition.trim()) errores.edition = 'La edición es obligatoria.'
  if (!DOCUMENT_TYPES.includes(formulario.documentType)) errores.documentType = 'El tipo es obligatorio.'
  if (!formulario.officialUrl.trim()) {
    errores.officialUrl = 'El enlace oficial es obligatorio.'
  } else if (!formulario.officialUrl.trim().startsWith('https://')) {
    errores.officialUrl = 'El enlace oficial debe iniciar con https://.'
  }
  if (!ACCESS_TYPES.includes(formulario.accessType)) errores.accessType = 'El tipo de acceso es obligatorio.'
  if (!formulario.sourceCitation.trim()) errores.sourceCitation = 'La cita de la fuente es obligatoria.'
  if (!SOURCE_STATUSES.includes(formulario.sourceStatus)) {
    errores.sourceStatus = 'El estado de la fuente es obligatorio.'
  }
  if (formulario.sourceStatus !== 'PENDIENTE' && !formulario.sourceVerifiedAt.trim()) {
    errores.sourceVerifiedAt = 'Indica la fecha de verificación para un estado distinto de PENDIENTE.'
  } else if (formulario.sourceVerifiedAt.trim()
    && Number.isNaN(Date.parse(formulario.sourceVerifiedAt.trim()))) {
    errores.sourceVerifiedAt = 'Usa una fecha ISO 8601, por ejemplo 2026-12-12T00:00:00Z.'
  }
  const orden = Number(formulario.sortOrder)
  if (!Number.isInteger(orden) || orden < 0) errores.sortOrder = 'El orden debe ser un entero mayor o igual a 0.'
  return errores
}

export function StandardsPanel() {
  const [familias, setFamilias] = useState<Family[]>([])
  const [normas, setNormas] = useState<Standard[]>([])
  const [total, setTotal] = useState(0)
  const [q, setQ] = useState('')
  const [qAplicada, setQAplicada] = useState('')
  const [incluirInactivas, setIncluirInactivas] = useState(true)
  const [recarga, setRecarga] = useState(0)
  const [cargando, setCargando] = useState(true)
  const [errorLista, setErrorLista] = useState('')
  const [aviso, setAviso] = useState('')
  const [errorGuardado, setErrorGuardado] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [editando, setEditando] = useState<Standard | null>(null)
  const [formulario, setFormulario] = useState<FormularioNorma>(FORMULARIO_VACIO)
  const [errores, setErrores] = useState<Record<string, string>>({})

  useEffect(() => {
    let activo = true
    void listFamilies()
      .then((datos) => {
        if (activo) setFamilias(datos)
      })
      .catch(() => {
        // El formulario muestra el error de familias al intentar guardar.
      })
    return () => {
      activo = false
    }
  }, [])

  useEffect(() => {
    let activo = true
    setCargando(true)
    setErrorLista('')
    void listStandards({ q: qAplicada, includeInactive: incluirInactivas, size: 100 })
      .then((pagina) => {
        if (!activo) return
        setNormas(pagina.content)
        setTotal(pagina.totalElements)
        setCargando(false)
      })
      .catch((error: unknown) => {
        if (!activo) return
        setNormas([])
        setErrorLista(mensajeDeError(error))
        setCargando(false)
      })
    return () => {
      activo = false
    }
  }, [qAplicada, incluirInactivas, recarga])

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setQAplicada(q.trim())
  }

  function limpiar() {
    setEditando(null)
    setFormulario(FORMULARIO_VACIO)
    setErrores({})
    setErrorGuardado('')
  }

  async function editar(norma: Standard) {
    setAviso('')
    setErrorGuardado('')
    setErrores({})
    try {
      const detalle = await getStandard(norma.id)
      setEditando(detalle)
      setFormulario({
        familyId: String(detalle.family.id),
        code: detalle.code,
        title: detalle.title,
        edition: detalle.edition,
        documentType: detalle.documentType,
        audience: detalle.audience ?? '',
        purpose: detalle.purpose ?? '',
        introduction: detalle.introduction ?? '',
        contentSummary: detalle.contentSummary ?? '',
        officialUrl: detalle.officialUrl,
        accessType: detalle.accessType,
        sourceCitation: detalle.sourceCitation ?? '',
        sourceStatus: detalle.sourceStatus,
        sourceVerifiedAt: detalle.sourceVerifiedAt ?? '',
        sortOrder: String(detalle.sortOrder ?? 0),
        active: detalle.active,
      })
    } catch (error) {
      setErrorLista(mensajeDeError(error))
    }
  }

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setAviso('')
    setErrorGuardado('')
    const encontrados = validar(formulario)
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) return

    const datos = {
      familyId: Number(formulario.familyId),
      code: formulario.code.trim(),
      title: formulario.title.trim(),
      edition: formulario.edition.trim(),
      documentType: formulario.documentType,
      audience: formulario.audience.trim(),
      purpose: formulario.purpose.trim(),
      introduction: formulario.introduction.trim(),
      contentSummary: formulario.contentSummary.trim(),
      officialUrl: formulario.officialUrl.trim(),
      accessType: formulario.accessType,
      sourceCitation: formulario.sourceCitation.trim(),
      sourceStatus: formulario.sourceStatus,
      sourceVerifiedAt: formulario.sourceVerifiedAt.trim() || null,
      sortOrder: Number(formulario.sortOrder),
      active: formulario.active,
    }
    setGuardando(true)
    try {
      if (editando) {
        await updateStandard(editando.id, datos)
        setAviso(`Norma «${datos.code}» actualizada y verificada en el servidor.`)
        setEditando(null)
      } else {
        await createStandard(datos)
        setAviso(`Norma «${datos.code}» creada y disponible en el catálogo público.`)
      }
      setFormulario(FORMULARIO_VACIO)
      setRecarga((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    } finally {
      setGuardando(false)
    }
  }

  async function desactivar(norma: Standard) {
    setAviso('')
    setErrorGuardado('')
    try {
      await deactivateStandard(norma.id)
      setAviso(`Norma «${norma.code}» desactivada; sus evaluaciones históricas se conservan.`)
      if (editando?.id === norma.id) limpiar()
      setRecarga((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    }
  }

  return (
    <div className="admin-panel">
      <div className="admin-toolbar">
        <form role="search" aria-label="Filtrar normas" onSubmit={buscar} noValidate>
          <div className="field admin-search-field">
            <label className="field-label" htmlFor="admin-standard-q">
              Buscar por código o título
            </label>
            <input
              id="admin-standard-q"
              type="search"
              value={q}
              maxLength={120}
              onChange={(evento) => setQ(evento.target.value)}
            />
          </div>
          <label className="check-field" htmlFor="admin-standard-inactive">
            <input
              id="admin-standard-inactive"
              type="checkbox"
              checked={incluirInactivas}
              onChange={(evento) => setIncluirInactivas(evento.target.checked)}
            />
            <span>Incluir inactivas</span>
          </label>
          <button type="submit" className="button button-primary button-sm">
            Buscar
          </button>
        </form>
      </div>

      {aviso && <Aviso tipo="exito">{aviso}</Aviso>}
      {errorGuardado && <Aviso tipo="error">{errorGuardado}</Aviso>}

      <div className="admin-layout admin-layout--stack">
        <section className="admin-list" aria-labelledby="admin-standard-list-title">
          <div className="admin-list-head">
            <div>
              <p className="eyebrow">Catálogo</p>
              <h2 id="admin-standard-list-title" className="display-sm">
                Normas y fichas
              </h2>
            </div>
            <span className="badge-chip">{total} normas</span>
          </div>

          {cargando && <Cargando>Cargando normas…</Cargando>}
          {errorLista && <Aviso tipo="error">{errorLista}</Aviso>}
          {!cargando && !errorLista && normas.length === 0 && (
            <EstadoVacio titulo="No hay normas que coincidan.">
              Crea una norma o ajusta el filtro de búsqueda.
            </EstadoVacio>
          )}

          {!cargando && !errorLista && normas.length > 0 && (
            <div className="table-scroll">
              <table className="data-table">
                <caption>Normas del catálogo, incluidas las inactivas si se solicita</caption>
                <thead>
                  <tr>
                    <th scope="col">Código</th>
                    <th scope="col">Título</th>
                    <th scope="col">Familia</th>
                    <th scope="col">Tipo</th>
                    <th scope="col">Estado</th>
                    <th scope="col">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {normas.map((norma) => (
                    <tr key={norma.id}>
                      <td>
                        <span className="badge-chip">{norma.code}</span>
                      </td>
                      <td className="cell-name">{norma.title}</td>
                      <td>{norma.family.name}</td>
                      <td>{norma.documentType}</td>
                      <td>
                        <span className={`status-pill ${norma.active ? 'is-active' : 'is-inactive'}`}>
                          {norma.active ? 'Activa' : 'Inactiva'}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="button button-outline-dark button-sm"
                            onClick={() => void editar(norma)}
                          >
                            Editar
                          </button>
                          {norma.active && (
                            <button
                              type="button"
                              className="button button-outline-red button-sm"
                              onClick={() => void desactivar(norma)}
                            >
                              Desactivar
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <p className="admin-help">
            Desactivar una norma no borra evaluaciones, respuestas ni evidencias. Para
            reactivarla, edítala y marca «Norma activa».
          </p>
        </section>

        <form
          className="admin-form admin-form--wide"
          aria-label={editando ? 'Editar norma' : 'Crear norma'}
          onSubmit={enviar}
          noValidate
        >
          <div className="admin-form-head">
            <p className="eyebrow">{editando ? 'Edición' : 'Alta'}</p>
            <h2 className="display-sm">{editando ? 'Editar norma' : 'Nueva norma'}</h2>
            <p>
              Los datos se publican en la ficha y el catálogo. Usa paráfrasis propia y una
              fuente oficial verificable; no copies documentos ISO protegidos.
            </p>
          </div>

          <div className="admin-form-grid">
            <div className="field">
              <label className="field-label" htmlFor="admin-standard-family">
                Familia
              </label>
              <select
                id="admin-standard-family"
                value={formulario.familyId}
                aria-invalid={Boolean(errores.familyId)}
                onChange={(evento) => setFormulario({ ...formulario, familyId: evento.target.value })}
              >
                <option value="">Selecciona una familia</option>
                {familias.map((familia) => (
                  <option key={familia.id} value={familia.id}>
                    {familia.name}
                  </option>
                ))}
              </select>
              {errores.familyId && <ErrorCampo id="admin-standard-family-error">{errores.familyId}</ErrorCampo>}
            </div>

            <div className="field">
              <label className="field-label" htmlFor="admin-standard-code">
                Código
              </label>
              <input
                id="admin-standard-code"
                value={formulario.code}
                maxLength={20}
                aria-invalid={Boolean(errores.code)}
                onChange={(evento) => setFormulario({ ...formulario, code: evento.target.value })}
              />
              {errores.code && <ErrorCampo id="admin-standard-code-error">{errores.code}</ErrorCampo>}
            </div>

            <div className="field admin-span-2">
              <label className="field-label" htmlFor="admin-standard-title">
                Título
              </label>
              <input
                id="admin-standard-title"
                value={formulario.title}
                maxLength={200}
                aria-invalid={Boolean(errores.title)}
                onChange={(evento) => setFormulario({ ...formulario, title: evento.target.value })}
              />
              {errores.title && <ErrorCampo id="admin-standard-title-error">{errores.title}</ErrorCampo>}
            </div>

            <div className="field">
              <label className="field-label" htmlFor="admin-standard-edition">
                Edición
              </label>
              <input
                id="admin-standard-edition"
                value={formulario.edition}
                maxLength={40}
                aria-invalid={Boolean(errores.edition)}
                onChange={(evento) => setFormulario({ ...formulario, edition: evento.target.value })}
              />
              {errores.edition && <ErrorCampo id="admin-standard-edition-error">{errores.edition}</ErrorCampo>}
            </div>

            <div className="field">
              <label className="field-label" htmlFor="admin-standard-document-type">
                Tipo de documento
              </label>
              <select
                id="admin-standard-document-type"
                value={formulario.documentType}
                onChange={(evento) =>
                  setFormulario({ ...formulario, documentType: evento.target.value as DocumentType })
                }
              >
                {DOCUMENT_TYPES.map((tipo) => (
                  <option key={tipo} value={tipo}>
                    {tipo}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label className="field-label" htmlFor="admin-standard-access-type">
                Tipo de acceso
              </label>
              <select
                id="admin-standard-access-type"
                value={formulario.accessType}
                onChange={(evento) =>
                  setFormulario({ ...formulario, accessType: evento.target.value as AccessType })
                }
              >
                {ACCESS_TYPES.map((tipo) => (
                  <option key={tipo} value={tipo}>
                    {tipo}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label className="field-label" htmlFor="admin-standard-source-status">
                Estado de la fuente
              </label>
              <select
                id="admin-standard-source-status"
                value={formulario.sourceStatus}
                onChange={(evento) =>
                  setFormulario({ ...formulario, sourceStatus: evento.target.value as SourceStatus })
                }
              >
                {SOURCE_STATUSES.map((estado) => (
                  <option key={estado} value={estado}>
                    {estado}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label className="field-label" htmlFor="admin-standard-verified-at">
                Fecha de verificación
              </label>
              <input
                id="admin-standard-verified-at"
                value={formulario.sourceVerifiedAt}
                placeholder="2026-12-12T00:00:00Z"
                aria-invalid={Boolean(errores.sourceVerifiedAt)}
                onChange={(evento) =>
                  setFormulario({ ...formulario, sourceVerifiedAt: evento.target.value })
                }
              />
              {errores.sourceVerifiedAt && (
                <ErrorCampo id="admin-standard-verified-error">{errores.sourceVerifiedAt}</ErrorCampo>
              )}
            </div>

            <div className="field admin-span-2">
              <label className="field-label" htmlFor="admin-standard-official-url">
                Enlace oficial
              </label>
              <input
                id="admin-standard-official-url"
                type="url"
                value={formulario.officialUrl}
                maxLength={500}
                placeholder="https://www.iso.org/standard/..."
                aria-invalid={Boolean(errores.officialUrl)}
                onChange={(evento) => setFormulario({ ...formulario, officialUrl: evento.target.value })}
              />
              {errores.officialUrl && (
                <ErrorCampo id="admin-standard-url-error">{errores.officialUrl}</ErrorCampo>
              )}
            </div>

            <div className="field admin-span-2">
              <label className="field-label" htmlFor="admin-standard-citation">
                Cita de la fuente
              </label>
              <textarea
                id="admin-standard-citation"
                rows={2}
                value={formulario.sourceCitation}
                maxLength={1000}
                aria-invalid={Boolean(errores.sourceCitation)}
                onChange={(evento) =>
                  setFormulario({ ...formulario, sourceCitation: evento.target.value })
                }
              />
              {errores.sourceCitation && (
                <ErrorCampo id="admin-standard-citation-error">{errores.sourceCitation}</ErrorCampo>
              )}
            </div>

            <div className="field admin-span-2">
              <label className="field-label" htmlFor="admin-standard-audience">
                Audiencia
              </label>
              <input
                id="admin-standard-audience"
                value={formulario.audience}
                maxLength={300}
                onChange={(evento) => setFormulario({ ...formulario, audience: evento.target.value })}
              />
            </div>

            <div className="field admin-span-2">
              <label className="field-label" htmlFor="admin-standard-purpose">
                Propósito
              </label>
              <textarea
                id="admin-standard-purpose"
                rows={3}
                value={formulario.purpose}
                maxLength={4000}
                onChange={(evento) => setFormulario({ ...formulario, purpose: evento.target.value })}
              />
            </div>

            <div className="field admin-span-2">
              <label className="field-label" htmlFor="admin-standard-introduction">
                Introducción
              </label>
              <textarea
                id="admin-standard-introduction"
                rows={4}
                value={formulario.introduction}
                maxLength={8000}
                onChange={(evento) => setFormulario({ ...formulario, introduction: evento.target.value })}
              />
            </div>

            <div className="field admin-span-2">
              <label className="field-label" htmlFor="admin-standard-summary">
                Contenido resumido
              </label>
              <textarea
                id="admin-standard-summary"
                rows={4}
                value={formulario.contentSummary}
                maxLength={8000}
                onChange={(evento) =>
                  setFormulario({ ...formulario, contentSummary: evento.target.value })
                }
              />
            </div>

            <div className="field">
              <label className="field-label" htmlFor="admin-standard-order">
                Orden
              </label>
              <input
                id="admin-standard-order"
                type="number"
                min={0}
                step={1}
                value={formulario.sortOrder}
                onChange={(evento) => setFormulario({ ...formulario, sortOrder: evento.target.value })}
              />
            </div>

            <label className="check-field" htmlFor="admin-standard-active">
              <input
                id="admin-standard-active"
                type="checkbox"
                checked={formulario.active}
                onChange={(evento) => setFormulario({ ...formulario, active: evento.target.checked })}
              />
              <span>Norma activa</span>
            </label>
          </div>

          <div className="admin-form-actions">
            <button type="submit" className="button button-primary" disabled={guardando}>
              {guardando ? 'Guardando…' : editando ? 'Guardar cambios' : 'Crear norma'}
            </button>
            {editando && (
              <button type="button" className="button button-outline-dark" onClick={limpiar}>
                Cancelar
              </button>
            )}
          </div>
        </form>
      </div>
    </div>
  )
}
