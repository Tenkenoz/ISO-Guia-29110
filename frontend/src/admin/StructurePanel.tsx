import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import {
  VALIDATION_STATUSES,
  createItem,
  createSection,
  deactivateItem,
  deactivateSection,
  listItems,
  listSections,
  listStandards,
  mensajeDeError,
  updateItem,
  updateSection,
} from './adminApi'
import type {
  ChecklistItem,
  Section,
  Standard,
  ValidationStatus,
} from './adminApi'
import { Aviso, Cargando, ErrorCampo, EstadoVacio } from './AdminFeedback'

interface FormularioApartado {
  code: string
  name: string
  description: string
  sortOrder: string
  active: boolean
}

interface FormularioItem {
  code: string
  statement: string
  expectedEvidence: string
  responsibleRole: string
  sortOrder: string
  active: boolean
  process: string
  activity: string
  task: string
  sourceDocument: string
  sourceReference: string
  sourceUrl: string
  validationStatus: ValidationStatus
}

const APARTADO_VACIO: FormularioApartado = {
  code: '',
  name: '',
  description: '',
  sortOrder: '0',
  active: true,
}

const ITEM_VACIO: FormularioItem = {
  code: '',
  statement: '',
  expectedEvidence: '',
  responsibleRole: '',
  sortOrder: '0',
  active: true,
  process: '',
  activity: '',
  task: '',
  sourceDocument: '',
  sourceReference: '',
  sourceUrl: '',
  validationStatus: 'PENDIENTE_VALIDACION',
}

function validarApartado(formulario: FormularioApartado): Record<string, string> {
  const errores: Record<string, string> = {}
  if (!formulario.code.trim()) errores.code = 'El código es obligatorio.'
  if (!formulario.name.trim()) errores.name = 'El nombre es obligatorio.'
  const orden = Number(formulario.sortOrder)
  if (!Number.isInteger(orden) || orden < 0) errores.sortOrder = 'El orden debe ser un entero mayor o igual a 0.'
  return errores
}

function validarItem(formulario: FormularioItem): Record<string, string> {
  const errores: Record<string, string> = {}
  if (!formulario.code.trim()) errores.code = 'El código es obligatorio.'
  if (!formulario.statement.trim()) errores.statement = 'El enunciado es obligatorio.'
  const orden = Number(formulario.sortOrder)
  if (!Number.isInteger(orden) || orden < 0) errores.sortOrder = 'El orden debe ser un entero mayor o igual a 0.'
  if (formulario.sourceUrl.trim() && !formulario.sourceUrl.trim().startsWith('https://')) {
    errores.sourceUrl = 'La fuente debe iniciar con https://.'
  }
  return errores
}

export function StructurePanel() {
  const [normas, setNormas] = useState<Standard[]>([])
  const [normaId, setNormaId] = useState('')
  const [apartados, setApartados] = useState<Section[]>([])
  const [apartadoId, setApartadoId] = useState('')
  const [items, setItems] = useState<ChecklistItem[]>([])
  const [cargandoNormas, setCargandoNormas] = useState(true)
  const [cargandoApartados, setCargandoApartados] = useState(false)
  const [cargandoItems, setCargandoItems] = useState(false)
  const [errorLista, setErrorLista] = useState('')
  const [aviso, setAviso] = useState('')
  const [errorGuardado, setErrorGuardado] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [recargaApartados, setRecargaApartados] = useState(0)
  const [recargaItems, setRecargaItems] = useState(0)

  const [editandoApartado, setEditandoApartado] = useState<Section | null>(null)
  const [formApartado, setFormApartado] = useState<FormularioApartado>(APARTADO_VACIO)
  const [erroresApartado, setErroresApartado] = useState<Record<string, string>>({})

  const [editandoItem, setEditandoItem] = useState<ChecklistItem | null>(null)
  const [formItem, setFormItem] = useState<FormularioItem>(ITEM_VACIO)
  const [erroresItem, setErroresItem] = useState<Record<string, string>>({})

  useEffect(() => {
    let activo = true
    void listStandards({ includeInactive: true, size: 100 })
      .then((pagina) => {
        if (!activo) return
        setNormas(pagina.content)
        setCargandoNormas(false)
      })
      .catch((error: unknown) => {
        if (!activo) return
        setErrorLista(mensajeDeError(error))
        setCargandoNormas(false)
      })
    return () => {
      activo = false
    }
  }, [])

  useEffect(() => {
    if (!normaId) {
      setApartados([])
      setApartadoId('')
      setItems([])
      return
    }
    let activo = true
    setCargandoApartados(true)
    setErrorLista('')
    void listSections(Number(normaId))
      .then((datos) => {
        if (!activo) return
        setApartados(datos)
        setApartadoId((actual) => (datos.some((a) => String(a.id) === actual) ? actual : ''))
        setCargandoApartados(false)
      })
      .catch((error: unknown) => {
        if (!activo) return
        setApartados([])
        setErrorLista(mensajeDeError(error))
        setCargandoApartados(false)
      })
    return () => {
      activo = false
    }
  }, [normaId, recargaApartados])

  useEffect(() => {
    if (!apartadoId) {
      setItems([])
      return
    }
    let activo = true
    setCargandoItems(true)
    setErrorLista('')
    void listItems(Number(apartadoId))
      .then((datos) => {
        if (!activo) return
        setItems(datos)
        setCargandoItems(false)
      })
      .catch((error: unknown) => {
        if (!activo) return
        setItems([])
        setErrorLista(mensajeDeError(error))
        setCargandoItems(false)
      })
    return () => {
      activo = false
    }
  }, [apartadoId, recargaItems])

  const apartadoSeleccionado = apartados.find((a) => String(a.id) === apartadoId) ?? null

  function limpiarApartado() {
    setEditandoApartado(null)
    setFormApartado(APARTADO_VACIO)
    setErroresApartado({})
    setErrorGuardado('')
  }

  function editarApartado(apartado: Section) {
    setEditandoApartado(apartado)
    setFormApartado({
      code: apartado.code,
      name: apartado.name,
      description: apartado.description ?? '',
      sortOrder: String(apartado.sortOrder),
      active: apartado.active,
    })
    setErroresApartado({})
    setErrorGuardado('')
    setAviso('')
  }

  async function enviarApartado(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setAviso('')
    setErrorGuardado('')
    const encontrados = validarApartado(formApartado)
    setErroresApartado(encontrados)
    if (Object.keys(encontrados).length > 0) return
    if (!normaId) {
      setErrorGuardado('Selecciona primero una norma.')
      return
    }

    const datos = {
      code: formApartado.code.trim(),
      name: formApartado.name.trim(),
      description: formApartado.description.trim(),
      sortOrder: Number(formApartado.sortOrder),
      active: formApartado.active,
    }
    setGuardando(true)
    try {
      if (editandoApartado) {
        await updateSection(editandoApartado.id, datos)
        setAviso(`Apartado «${datos.code}» actualizado.`)
      } else {
        const creado = await createSection(Number(normaId), datos)
        setApartadoId(String(creado.id))
        setAviso(`Apartado «${datos.code}» creado.`)
      }
      setFormApartado(APARTADO_VACIO)
      setEditandoApartado(null)
      setRecargaApartados((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    } finally {
      setGuardando(false)
    }
  }

  async function eliminarApartado(apartado: Section) {
    setAviso('')
    setErrorGuardado('')
    try {
      await deactivateSection(apartado.id)
      setAviso(`Apartado «${apartado.code}» desactivado.`)
      if (String(apartado.id) === apartadoId) setApartadoId('')
      if (editandoApartado?.id === apartado.id) limpiarApartado()
      setRecargaApartados((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    }
  }

  function limpiarItem() {
    setEditandoItem(null)
    setFormItem(ITEM_VACIO)
    setErroresItem({})
    setErrorGuardado('')
  }

  function editarItem(item: ChecklistItem) {
    setEditandoItem(item)
    setFormItem({
      code: item.code,
      statement: item.statement,
      expectedEvidence: item.expectedEvidence ?? '',
      responsibleRole: item.responsibleRole ?? '',
      sortOrder: String(item.sortOrder),
      active: item.active,
      process: item.process ?? '',
      activity: item.activity ?? '',
      task: item.task ?? '',
      sourceDocument: item.sourceDocument ?? '',
      sourceReference: item.sourceReference ?? '',
      sourceUrl: item.sourceUrl ?? '',
      validationStatus: item.validationStatus,
    })
    setErroresItem({})
    setErrorGuardado('')
    setAviso('')
  }

  async function enviarItem(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setAviso('')
    setErrorGuardado('')
    const encontrados = validarItem(formItem)
    setErroresItem(encontrados)
    if (Object.keys(encontrados).length > 0) return
    if (!apartadoId) {
      setErrorGuardado('Selecciona primero un apartado.')
      return
    }

    const datos = {
      code: formItem.code.trim(),
      statement: formItem.statement.trim(),
      expectedEvidence: formItem.expectedEvidence.trim(),
      responsibleRole: formItem.responsibleRole.trim(),
      sortOrder: Number(formItem.sortOrder),
      active: formItem.active,
      process: formItem.process.trim(),
      activity: formItem.activity.trim(),
      task: formItem.task.trim(),
      sourceDocument: formItem.sourceDocument.trim(),
      sourceReference: formItem.sourceReference.trim(),
      sourceUrl: formItem.sourceUrl.trim(),
      validationStatus: formItem.validationStatus,
    }
    setGuardando(true)
    try {
      if (editandoItem) {
        await updateItem(editandoItem.id, datos)
        setAviso(`Ítem «${datos.code}» actualizado.`)
      } else {
        await createItem(Number(apartadoId), datos)
        setAviso(`Ítem «${datos.code}» creado.`)
      }
      setFormItem(ITEM_VACIO)
      setEditandoItem(null)
      setRecargaItems((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    } finally {
      setGuardando(false)
    }
  }

  async function eliminarItem(item: ChecklistItem) {
    setAviso('')
    setErrorGuardado('')
    try {
      await deactivateItem(item.id)
      setAviso(`Ítem «${item.code}» desactivado.`)
      if (editandoItem?.id === item.id) limpiarItem()
      setRecargaItems((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    }
  }

  return (
    <div className="admin-panel">
      <section className="admin-selector" aria-labelledby="admin-structure-title">
        <div>
          <p className="eyebrow">Contenido</p>
          <h2 id="admin-structure-title" className="display-sm">
            Apartados e ítems de checklist
          </h2>
          <p>
            Selecciona una norma y luego un apartado. Los cambios se publican en el
            checklist público sin recompilar.
          </p>
        </div>
        <div className="field admin-selector-field">
          <label className="field-label" htmlFor="admin-structure-standard">
            Norma
          </label>
          <select
            id="admin-structure-standard"
            value={normaId}
            disabled={cargandoNormas}
            onChange={(evento) => {
              setNormaId(evento.target.value)
              setApartadoId('')
              limpiarApartado()
              limpiarItem()
            }}
          >
            <option value="">{cargandoNormas ? 'Cargando normas…' : 'Selecciona una norma'}</option>
            {normas.map((norma) => (
              <option key={norma.id} value={norma.id}>
                {norma.code} · {norma.title}
              </option>
            ))}
          </select>
        </div>
      </section>

      {aviso && <Aviso tipo="exito">{aviso}</Aviso>}
      {errorGuardado && <Aviso tipo="error">{errorGuardado}</Aviso>}
      {errorLista && <Aviso tipo="error">{errorLista}</Aviso>}

      {!normaId && !cargandoNormas && (
        <EstadoVacio titulo="Elige una norma para comenzar.">
          Después podrás crear apartados e ítems y ajustar su trazabilidad.
        </EstadoVacio>
      )}

      {normaId && (
        <>
          <div className="admin-layout">
            <section className="admin-list" aria-labelledby="admin-section-list-title">
              <div className="admin-list-head">
                <div>
                  <p className="eyebrow">Estructura</p>
                  <h3 id="admin-section-list-title" className="display-sm">
                    Apartados
                  </h3>
                </div>
                <span className="badge-chip">{apartados.length} apartados</span>
              </div>

              {cargandoApartados && <Cargando>Cargando apartados…</Cargando>}
              {!cargandoApartados && apartados.length === 0 && (
                <EstadoVacio titulo="La norma aún no tiene apartados.">
                  Crea el primer apartado con el formulario.
                </EstadoVacio>
              )}
              {!cargandoApartados && apartados.length > 0 && (
                <div className="table-scroll">
                  <table className="data-table">
                    <caption>Apartados de la norma seleccionada</caption>
                    <thead>
                      <tr>
                        <th scope="col">Orden</th>
                        <th scope="col">Código</th>
                        <th scope="col">Nombre</th>
                        <th scope="col">Estado</th>
                        <th scope="col">Acciones</th>
                      </tr>
                    </thead>
                    <tbody>
                      {apartados.map((apartado) => (
                        <tr
                          key={apartado.id}
                          className={String(apartado.id) === apartadoId ? 'is-selected' : undefined}
                        >
                          <td>{apartado.sortOrder}</td>
                          <td>
                            <button
                              type="button"
                              className="link-button"
                              onClick={() => {
                                setApartadoId(String(apartado.id))
                                limpiarItem()
                              }}
                              aria-pressed={String(apartado.id) === apartadoId}
                            >
                              {apartado.code}
                            </button>
                          </td>
                          <td className="cell-name">{apartado.name}</td>
                          <td>
                            <span className={`status-pill ${apartado.active ? 'is-active' : 'is-inactive'}`}>
                              {apartado.active ? 'Activo' : 'Inactivo'}
                            </span>
                          </td>
                          <td>
                            <div className="row-actions">
                              <button
                                type="button"
                                className="button button-outline-dark button-sm"
                                onClick={() => editarApartado(apartado)}
                              >
                                Editar
                              </button>
                              {apartado.active && (
                                <button
                                  type="button"
                                  className="button button-outline-red button-sm"
                                  onClick={() => void eliminarApartado(apartado)}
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
            </section>

            <form className="admin-form" aria-label={editandoApartado ? 'Editar apartado' : 'Crear apartado'} onSubmit={enviarApartado} noValidate>
              <div className="admin-form-head">
                <p className="eyebrow">{editandoApartado ? 'Edición' : 'Alta'}</p>
                <h3 className="display-sm">{editandoApartado ? 'Editar apartado' : 'Nuevo apartado'}</h3>
                <p>El código y el orden deben ser únicos dentro de la norma.</p>
              </div>
              <div className="field">
                <label className="field-label" htmlFor="admin-section-code">
                  Código
                </label>
                <input
                  id="admin-section-code"
                  value={formApartado.code}
                  maxLength={20}
                  aria-invalid={Boolean(erroresApartado.code)}
                  onChange={(evento) => setFormApartado({ ...formApartado, code: evento.target.value })}
                />
                {erroresApartado.code && <ErrorCampo id="admin-section-code-error">{erroresApartado.code}</ErrorCampo>}
              </div>
              <div className="field">
                <label className="field-label" htmlFor="admin-section-name">
                  Nombre
                </label>
                <input
                  id="admin-section-name"
                  value={formApartado.name}
                  maxLength={200}
                  aria-invalid={Boolean(erroresApartado.name)}
                  onChange={(evento) => setFormApartado({ ...formApartado, name: evento.target.value })}
                />
                {erroresApartado.name && <ErrorCampo id="admin-section-name-error">{erroresApartado.name}</ErrorCampo>}
              </div>
              <div className="field">
                <label className="field-label" htmlFor="admin-section-description">
                  Descripción
                </label>
                <textarea
                  id="admin-section-description"
                  rows={3}
                  value={formApartado.description}
                  maxLength={4000}
                  onChange={(evento) => setFormApartado({ ...formApartado, description: evento.target.value })}
                />
              </div>
              <div className="field">
                <label className="field-label" htmlFor="admin-section-order">
                  Orden
                </label>
                <input
                  id="admin-section-order"
                  type="number"
                  min={0}
                  step={1}
                  value={formApartado.sortOrder}
                  aria-invalid={Boolean(erroresApartado.sortOrder)}
                  onChange={(evento) => setFormApartado({ ...formApartado, sortOrder: evento.target.value })}
                />
                {erroresApartado.sortOrder && <ErrorCampo id="admin-section-order-error">{erroresApartado.sortOrder}</ErrorCampo>}
              </div>
              <label className="check-field" htmlFor="admin-section-active">
                <input
                  id="admin-section-active"
                  type="checkbox"
                  checked={formApartado.active}
                  onChange={(evento) => setFormApartado({ ...formApartado, active: evento.target.checked })}
                />
                <span>Apartado activo</span>
              </label>
              <div className="admin-form-actions">
                <button type="submit" className="button button-primary" disabled={guardando}>
                  {guardando ? 'Guardando…' : editandoApartado ? 'Guardar cambios' : 'Crear apartado'}
                </button>
                {editandoApartado && (
                  <button type="button" className="button button-outline-dark" onClick={limpiarApartado}>
                    Cancelar
                  </button>
                )}
              </div>
            </form>
          </div>

          {apartadoSeleccionado && (
            <div className="admin-layout admin-layout--items">
              <section className="admin-list" aria-labelledby="admin-item-list-title">
                <div className="admin-list-head">
                  <div>
                    <p className="eyebrow">Checklist</p>
                    <h3 id="admin-item-list-title" className="display-sm">
                      Ítems de {apartadoSeleccionado.code}
                    </h3>
                  </div>
                  <span className="badge-chip">{items.length} ítems</span>
                </div>

                {cargandoItems && <Cargando>Cargando ítems…</Cargando>}
                {!cargandoItems && items.length === 0 && (
                  <EstadoVacio titulo="El apartado aún no tiene ítems.">
                    Crea el primer ítem con el formulario.
                  </EstadoVacio>
                )}
                {!cargandoItems && items.length > 0 && (
                  <div className="table-scroll">
                    <table className="data-table">
                      <caption>Ítems del apartado {apartadoSeleccionado.code}</caption>
                      <thead>
                        <tr>
                          <th scope="col">Orden</th>
                          <th scope="col">Código</th>
                          <th scope="col">Enunciado</th>
                          <th scope="col">Estado</th>
                          <th scope="col">Validación</th>
                          <th scope="col">Acciones</th>
                        </tr>
                      </thead>
                      <tbody>
                        {items.map((item) => (
                          <tr key={item.id}>
                            <td>{item.sortOrder}</td>
                            <td>
                              <span className="badge-chip">{item.code}</span>
                            </td>
                            <td className="cell-name admin-cell-wrap">{item.statement}</td>
                            <td>
                              <span className={`status-pill ${item.active ? 'is-active' : 'is-inactive'}`}>
                                {item.active ? 'Activo' : 'Inactivo'}
                              </span>
                            </td>
                            <td>{item.validationStatus}</td>
                            <td>
                              <div className="row-actions">
                                <button
                                  type="button"
                                  className="button button-outline-dark button-sm"
                                  onClick={() => editarItem(item)}
                                >
                                  Editar
                                </button>
                                {item.active && (
                                  <button
                                    type="button"
                                    className="button button-outline-red button-sm"
                                    onClick={() => void eliminarItem(item)}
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
              </section>

              <form className="admin-form" aria-label={editandoItem ? 'Editar ítem' : 'Crear ítem'} onSubmit={enviarItem} noValidate>
                <div className="admin-form-head">
                  <p className="eyebrow">{editandoItem ? 'Edición' : 'Alta'}</p>
                  <h3 className="display-sm">{editandoItem ? 'Editar ítem' : 'Nuevo ítem'}</h3>
                  <p>El enunciado debe ser paráfrasis propia. No copies texto normativo protegido.</p>
                </div>
                <div className="field">
                  <label className="field-label" htmlFor="admin-item-code">
                    Código
                  </label>
                  <input
                    id="admin-item-code"
                    value={formItem.code}
                    maxLength={30}
                    aria-invalid={Boolean(erroresItem.code)}
                    onChange={(evento) => setFormItem({ ...formItem, code: evento.target.value })}
                  />
                  {erroresItem.code && <ErrorCampo id="admin-item-code-error">{erroresItem.code}</ErrorCampo>}
                </div>
                <div className="field">
                  <label className="field-label" htmlFor="admin-item-statement">
                    Enunciado
                  </label>
                  <textarea
                    id="admin-item-statement"
                    rows={4}
                    value={formItem.statement}
                    maxLength={4000}
                    aria-invalid={Boolean(erroresItem.statement)}
                    onChange={(evento) => setFormItem({ ...formItem, statement: evento.target.value })}
                  />
                  {erroresItem.statement && <ErrorCampo id="admin-item-statement-error">{erroresItem.statement}</ErrorCampo>}
                </div>
                <div className="field">
                  <label className="field-label" htmlFor="admin-item-evidence">
                    Evidencia esperada
                  </label>
                  <textarea
                    id="admin-item-evidence"
                    rows={2}
                    value={formItem.expectedEvidence}
                    maxLength={2000}
                    onChange={(evento) => setFormItem({ ...formItem, expectedEvidence: evento.target.value })}
                  />
                </div>
                <div className="field">
                  <label className="field-label" htmlFor="admin-item-role">
                    Rol responsable
                  </label>
                  <input
                    id="admin-item-role"
                    value={formItem.responsibleRole}
                    maxLength={20}
                    placeholder="GP, LT, CL"
                    onChange={(evento) => setFormItem({ ...formItem, responsibleRole: evento.target.value })}
                  />
                </div>
                <div className="field">
                  <label className="field-label" htmlFor="admin-item-order">
                    Orden
                  </label>
                  <input
                    id="admin-item-order"
                    type="number"
                    min={0}
                    step={1}
                    value={formItem.sortOrder}
                    aria-invalid={Boolean(erroresItem.sortOrder)}
                    onChange={(evento) => setFormItem({ ...formItem, sortOrder: evento.target.value })}
                  />
                  {erroresItem.sortOrder && <ErrorCampo id="admin-item-order-error">{erroresItem.sortOrder}</ErrorCampo>}
                </div>
                <label className="check-field" htmlFor="admin-item-active">
                  <input
                    id="admin-item-active"
                    type="checkbox"
                    checked={formItem.active}
                    onChange={(evento) => setFormItem({ ...formItem, active: evento.target.checked })}
                  />
                  <span>Ítem activo</span>
                </label>

                <details className="admin-details">
                  <summary>Trazabilidad y fuente (opcional)</summary>
                  <div className="field">
                    <label className="field-label" htmlFor="admin-item-process">
                      Proceso
                    </label>
                    <input
                      id="admin-item-process"
                      value={formItem.process}
                      maxLength={200}
                      onChange={(evento) => setFormItem({ ...formItem, process: evento.target.value })}
                    />
                  </div>
                  <div className="field">
                    <label className="field-label" htmlFor="admin-item-activity">
                      Actividad
                    </label>
                    <input
                      id="admin-item-activity"
                      value={formItem.activity}
                      maxLength={200}
                      onChange={(evento) => setFormItem({ ...formItem, activity: evento.target.value })}
                    />
                  </div>
                  <div className="field">
                    <label className="field-label" htmlFor="admin-item-task">
                      Tarea
                    </label>
                    <input
                      id="admin-item-task"
                      value={formItem.task}
                      maxLength={300}
                      onChange={(evento) => setFormItem({ ...formItem, task: evento.target.value })}
                    />
                  </div>
                  <div className="field">
                    <label className="field-label" htmlFor="admin-item-source-document">
                      Documento fuente
                    </label>
                    <input
                      id="admin-item-source-document"
                      value={formItem.sourceDocument}
                      maxLength={500}
                      onChange={(evento) => setFormItem({ ...formItem, sourceDocument: evento.target.value })}
                    />
                  </div>
                  <div className="field">
                    <label className="field-label" htmlFor="admin-item-source-reference">
                      Referencia documental
                    </label>
                    <input
                      id="admin-item-source-reference"
                      value={formItem.sourceReference}
                      maxLength={500}
                      onChange={(evento) => setFormItem({ ...formItem, sourceReference: evento.target.value })}
                    />
                  </div>
                  <div className="field">
                    <label className="field-label" htmlFor="admin-item-source-url">
                      URL de la fuente
                    </label>
                    <input
                      id="admin-item-source-url"
                      type="url"
                      value={formItem.sourceUrl}
                      maxLength={1000}
                      aria-invalid={Boolean(erroresItem.sourceUrl)}
                      onChange={(evento) => setFormItem({ ...formItem, sourceUrl: evento.target.value })}
                    />
                    {erroresItem.sourceUrl && <ErrorCampo id="admin-item-url-error">{erroresItem.sourceUrl}</ErrorCampo>}
                  </div>
                  <div className="field">
                    <label className="field-label" htmlFor="admin-item-validation">
                      Estado de validación
                    </label>
                    <select
                      id="admin-item-validation"
                      value={formItem.validationStatus}
                      onChange={(evento) =>
                        setFormItem({
                          ...formItem,
                          validationStatus: evento.target.value as ValidationStatus,
                        })
                      }
                    >
                      {VALIDATION_STATUSES.map((estado) => (
                        <option key={estado} value={estado}>
                          {estado}
                        </option>
                      ))}
                    </select>
                  </div>
                </details>

                <div className="admin-form-actions">
                  <button type="submit" className="button button-primary" disabled={guardando}>
                    {guardando ? 'Guardando…' : editandoItem ? 'Guardar cambios' : 'Crear ítem'}
                  </button>
                  {editandoItem && (
                    <button type="button" className="button button-outline-dark" onClick={limpiarItem}>
                      Cancelar
                    </button>
                  )}
                </div>
              </form>
            </div>
          )}
        </>
      )}
    </div>
  )
}
