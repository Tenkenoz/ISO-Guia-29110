import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { createFamily, deleteFamily, listFamilies, mensajeDeError, updateFamily } from './adminApi'
import type { Family } from './adminApi'
import { Aviso, Cargando, ErrorCampo, EstadoVacio } from './AdminFeedback'

interface FormularioFamilia {
  code: string
  name: string
  description: string
  sortOrder: string
}

const FORMULARIO_VACIO: FormularioFamilia = {
  code: '',
  name: '',
  description: '',
  sortOrder: '0',
}

function validar(formulario: FormularioFamilia): Record<string, string> {
  const errores: Record<string, string> = {}
  if (!formulario.code.trim()) errores.code = 'El código es obligatorio.'
  if (!formulario.name.trim()) errores.name = 'El nombre es obligatorio.'
  const orden = Number(formulario.sortOrder)
  if (!Number.isInteger(orden) || orden < 0) errores.sortOrder = 'El orden debe ser un entero mayor o igual a 0.'
  return errores
}

export function FamiliesPanel() {
  const [familias, setFamilias] = useState<Family[]>([])
  const [cargando, setCargando] = useState(true)
  const [errorLista, setErrorLista] = useState('')
  const [aviso, setAviso] = useState('')
  const [errorGuardado, setErrorGuardado] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [recarga, setRecarga] = useState(0)
  const [editando, setEditando] = useState<Family | null>(null)
  const [formulario, setFormulario] = useState<FormularioFamilia>(FORMULARIO_VACIO)
  const [errores, setErrores] = useState<Record<string, string>>({})

  useEffect(() => {
    let activo = true
    setCargando(true)
    setErrorLista('')
    void listFamilies()
      .then((datos) => {
        if (!activo) return
        setFamilias(datos)
        setCargando(false)
      })
      .catch((error: unknown) => {
        if (!activo) return
        setFamilias([])
        setErrorLista(mensajeDeError(error))
        setCargando(false)
      })
    return () => {
      activo = false
    }
  }, [recarga])

  function limpiar() {
    setEditando(null)
    setFormulario(FORMULARIO_VACIO)
    setErrores({})
    setErrorGuardado('')
  }

  function editar(familia: Family) {
    setEditando(familia)
    setFormulario({
      code: familia.code,
      name: familia.name,
      description: familia.description ?? '',
      sortOrder: String(familia.sortOrder ?? 0),
    })
    setErrores({})
    setErrorGuardado('')
    setAviso('')
  }

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setAviso('')
    setErrorGuardado('')
    const encontrados = validar(formulario)
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) return

    const datos = {
      code: formulario.code.trim(),
      name: formulario.name.trim(),
      description: formulario.description.trim(),
      sortOrder: Number(formulario.sortOrder),
    }
    setGuardando(true)
    try {
      if (editando) {
        await updateFamily(editando.id, datos)
        setAviso(`Familia «${datos.name}» actualizada y verificada en el servidor.`)
        setEditando(null)
      } else {
        await createFamily(datos)
        setAviso(`Familia «${datos.name}» creada. Ya puede añadir normas sin recompilar.`)
      }
      setFormulario(FORMULARIO_VACIO)
      setRecarga((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    } finally {
      setGuardando(false)
    }
  }

  async function eliminar(familia: Family) {
    setAviso('')
    setErrorGuardado('')
    try {
      await deleteFamily(familia.id)
      setAviso(`Familia «${familia.name}» eliminada.`)
      if (editando?.id === familia.id) limpiar()
      setRecarga((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    }
  }

  return (
    <div className="admin-panel">
      {aviso && <Aviso tipo="exito">{aviso}</Aviso>}
      {errorGuardado && <Aviso tipo="error">{errorGuardado}</Aviso>}

      <div className="admin-layout">
        <section className="admin-list" aria-labelledby="admin-family-list-title">
          <div className="admin-list-head">
            <div>
              <p className="eyebrow">Catálogo</p>
              <h2 id="admin-family-list-title" className="display-sm">
                Familias de normas
              </h2>
            </div>
            <span className="badge-chip">{familias.length} familias</span>
          </div>

          {cargando && <Cargando>Cargando familias…</Cargando>}
          {errorLista && <Aviso tipo="error">{errorLista}</Aviso>}
          {!cargando && !errorLista && familias.length === 0 && (
            <EstadoVacio titulo="Aún no hay familias.">
              Crea la primera familia para organizar las normas del catálogo.
            </EstadoVacio>
          )}

          {!cargando && !errorLista && familias.length > 0 && (
            <div className="table-scroll">
              <table className="data-table">
                <caption>Familias registradas</caption>
                <thead>
                  <tr>
                    <th scope="col">Orden</th>
                    <th scope="col">Código</th>
                    <th scope="col">Nombre</th>
                    <th scope="col">Descripción</th>
                    <th scope="col">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {familias.map((familia) => (
                    <tr key={familia.id}>
                      <td>{familia.sortOrder}</td>
                      <td>
                        <span className="badge-chip">{familia.code}</span>
                      </td>
                      <td className="cell-name">{familia.name}</td>
                      <td>{familia.description || '—'}</td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="button button-outline-dark button-sm"
                            onClick={() => editar(familia)}
                          >
                            Editar
                          </button>
                          <button
                            type="button"
                            className="button button-outline-red button-sm"
                            onClick={() => void eliminar(familia)}
                          >
                            Eliminar
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <p className="admin-help">
            Una familia con normas no se elimina: el servidor responde 409 para proteger el
            catálogo y el historial. Reasigna o desactiva sus normas primero.
          </p>
        </section>

        <form
          className="admin-form"
          aria-label={editando ? 'Editar familia' : 'Crear familia'}
          onSubmit={enviar}
          noValidate
        >
          <div className="admin-form-head">
            <p className="eyebrow">{editando ? 'Edición' : 'Alta'}</p>
            <h2 className="display-sm">{editando ? 'Editar familia' : 'Nueva familia'}</h2>
            <p>El código y el orden agrupan las normas en la biblioteca y el mapa.</p>
          </div>

          <div className="field">
            <label className="field-label" htmlFor="admin-family-code">
              Código
            </label>
            <input
              id="admin-family-code"
              value={formulario.code}
              maxLength={30}
              aria-invalid={Boolean(errores.code)}
              aria-describedby={errores.code ? 'admin-family-code-error' : undefined}
              onChange={(evento) => setFormulario({ ...formulario, code: evento.target.value })}
            />
            {errores.code && <ErrorCampo id="admin-family-code-error">{errores.code}</ErrorCampo>}
          </div>

          <div className="field">
            <label className="field-label" htmlFor="admin-family-name">
              Nombre
            </label>
            <input
              id="admin-family-name"
              value={formulario.name}
              maxLength={120}
              aria-invalid={Boolean(errores.name)}
              aria-describedby={errores.name ? 'admin-family-name-error' : undefined}
              onChange={(evento) => setFormulario({ ...formulario, name: evento.target.value })}
            />
            {errores.name && <ErrorCampo id="admin-family-name-error">{errores.name}</ErrorCampo>}
          </div>

          <div className="field">
            <label className="field-label" htmlFor="admin-family-description">
              Descripción
            </label>
            <textarea
              id="admin-family-description"
              rows={4}
              value={formulario.description}
              maxLength={4000}
              onChange={(evento) => setFormulario({ ...formulario, description: evento.target.value })}
            />
          </div>

          <div className="field">
            <label className="field-label" htmlFor="admin-family-order">
              Orden
            </label>
            <input
              id="admin-family-order"
              type="number"
              min={0}
              step={1}
              value={formulario.sortOrder}
              aria-invalid={Boolean(errores.sortOrder)}
              aria-describedby={errores.sortOrder ? 'admin-family-order-error' : undefined}
              onChange={(evento) => setFormulario({ ...formulario, sortOrder: evento.target.value })}
            />
            {errores.sortOrder && <ErrorCampo id="admin-family-order-error">{errores.sortOrder}</ErrorCampo>}
          </div>

          <div className="admin-form-actions">
            <button type="submit" className="button button-primary" disabled={guardando}>
              {guardando ? 'Guardando…' : editando ? 'Guardar cambios' : 'Crear familia'}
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
