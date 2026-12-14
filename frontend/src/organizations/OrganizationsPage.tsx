import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { useAuth } from '../auth/useAuth'
import { OrganizationsIcon, SearchIcon } from '../components/FieldIcons'
import {
  createOrganization,
  deactivateOrganization,
  getOrganization,
  listOrganizations,
  mensajeDeError,
  TARGET_PROFILES,
  updateOrganization,
} from './organizationsApi'
import type {
  Organization,
  OrganizationPage as OrganizationPageWire,
  TargetProfile,
} from './organizationsApi'

const PAGE_SIZE = 20

interface Formulario {
  name: string
  teamSize: string
  targetProfile: TargetProfile
}

const FORMULARIO_VACIO: Formulario = { name: '', teamSize: '', targetProfile: 'ENTRADA' }

function formularioDesde(organization: Organization): Formulario {
  return {
    name: organization.name,
    teamSize: String(organization.teamSize),
    targetProfile: organization.targetProfile,
  }
}

function validar(formulario: Formulario): Record<string, string> {
  const errores: Record<string, string> = {}
  const nombre = formulario.name.trim()
  if (!nombre) {
    errores.name = 'El nombre es obligatorio.'
  } else if (nombre.length > 200) {
    errores.name = 'El nombre no puede superar los 200 caracteres.'
  }

  const tamano = formulario.teamSize.trim()
  if (!tamano) {
    errores.teamSize = 'El tamaño del equipo es obligatorio.'
  } else {
    const numero = Number(tamano)
    if (!Number.isFinite(numero) || !Number.isInteger(numero)) {
      errores.teamSize = 'El tamaño del equipo debe ser un número entero.'
    } else if (numero < 1 || numero > 10000) {
      errores.teamSize = 'El tamaño del equipo debe estar entre 1 y 10000.'
    }
  }

  if (!TARGET_PROFILES.includes(formulario.targetProfile)) {
    errores.targetProfile = 'El perfil objetivo es obligatorio.'
  }
  return errores
}

export function OrganizationsPage() {
  const { sesion } = useAuth()
  const rol = sesion?.usuario.rol
  const esAdministrador = rol === 'ADMINISTRADOR'
  const puedeEscribir = rol === 'ADMINISTRADOR' || rol === 'EVALUADOR'

  const [q, setQ] = useState('')
  const [qAplicada, setQAplicada] = useState('')
  const [page, setPage] = useState(0)
  const [includeInactive, setIncludeInactive] = useState(false)
  const [recarga, setRecarga] = useState(0)
  const [pagina, setPagina] = useState<OrganizationPageWire | null>(null)
  const [cargando, setCargando] = useState(true)
  const [errorLista, setErrorLista] = useState('')
  const [aviso, setAviso] = useState('')
  const [errorGuardado, setErrorGuardado] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [editando, setEditando] = useState<Organization | null>(null)
  const [formulario, setFormulario] = useState<Formulario>(FORMULARIO_VACIO)
  const [errores, setErrores] = useState<Record<string, string>>({})

  useEffect(() => {
    let activo = true
    setCargando(true)
    setErrorLista('')
    void listOrganizations({ q: qAplicada, page, size: PAGE_SIZE, includeInactive })
      .then((resultado) => {
        if (!activo) return
        setPagina(resultado)
        setCargando(false)
      })
      .catch((error: unknown) => {
        if (!activo) return
        setPagina(null)
        setErrorLista(mensajeDeError(error))
        setCargando(false)
      })
    return () => {
      activo = false
    }
  }, [qAplicada, page, includeInactive, recarga])

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setPage(0)
    setQAplicada(q.trim())
  }

  function limpiarFormulario() {
    setEditando(null)
    setFormulario(FORMULARIO_VACIO)
    setErrores({})
    setErrorGuardado('')
  }

  function editar(organization: Organization) {
    setEditando(organization)
    setFormulario(formularioDesde(organization))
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
      name: formulario.name.trim(),
      teamSize: Number(formulario.teamSize),
      targetProfile: formulario.targetProfile,
    }
    setGuardando(true)
    try {
      if (editando) {
        await updateOrganization(editando.id, { ...datos, version: editando.version })
        // Re-consulta el recurso persistido; no se muestra un éxito optimista.
        const persistida = await getOrganization(editando.id)
        setEditando(persistida)
        setFormulario(formularioDesde(persistida))
        setAviso('Organización actualizada y verificada en el servidor.')
      } else {
        const creada = await createOrganization(datos)
        const persistida = await getOrganization(creada.id)
        setFormulario(FORMULARIO_VACIO)
        setAviso(`Organización «${persistida.name}» creada y verificada en el servidor.`)
      }
      setRecarga((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    } finally {
      setGuardando(false)
    }
  }

  async function desactivar(organization: Organization) {
    setErrorGuardado('')
    setAviso('')
    try {
      await deactivateOrganization(organization.id)
      if (editando?.id === organization.id) limpiarFormulario()
      setAviso(`Organización «${organization.name}» desactivada. El historial se conserva.`)
      setRecarga((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    }
  }

  const contenido = pagina?.content ?? []
  const totalPages = pagina?.totalPages ?? 0

  return (
    <div className="page">
      <section className="page-head">
        <div className="page-head-inner page-head-inner--split">
          <div className="page-head-copy">
            <p className="eyebrow">Gestión organizacional</p>
            <h1 className="display-lg">Organizaciones</h1>
            <p className="lead">
              Registre y consulte las organizaciones o proyectos que se evaluarán. Los
              consultores acceden en modo lectura; la baja lógica conserva el historial.
            </p>
            <div className="tag-row">
              <span className="badge-chip">M7 · Administración</span>
              <span className="badge-chip">{puedeEscribir ? 'Edición habilitada' : 'Solo lectura'}</span>
              {esAdministrador && <span className="badge-chip">Acceso administrador</span>}
            </div>
          </div>
          <span className="page-head-icon" aria-hidden="true">
            <OrganizationsIcon />
          </span>
        </div>
      </section>

      <section className="content-band">
        <div className="org-toolbar">
          <form role="search" aria-label="Filtrar organizaciones" onSubmit={buscar} noValidate>
            <div className="field org-search-field">
              <label className="field-label" htmlFor="organization-search">
                Buscar
              </label>
              <span className="field-control">
                <SearchIcon className="field-icon" />
                <input
                  id="organization-search"
                  name="q"
                  type="search"
                  value={q}
                  maxLength={120}
                  placeholder="Nombre de la organización"
                  onChange={(evento) => setQ(evento.target.value)}
                />
              </span>
            </div>
            <button type="submit" className="button button-primary button-sm">
              Buscar
            </button>
            {esAdministrador && (
              <label className="check-field" htmlFor="organization-include-inactive">
                <input
                  id="organization-include-inactive"
                  name="includeInactive"
                  type="checkbox"
                  checked={includeInactive}
                  onChange={(evento) => {
                    setIncludeInactive(evento.target.checked)
                    setPage(0)
                  }}
                />
                <span>Incluir inactivas</span>
              </label>
            )}
          </form>
        </div>

        {aviso && (
          <p role="status" className="org-notice org-notice-success">
            {aviso}
          </p>
        )}
        {errorGuardado && (
          <p role="alert" className="org-notice org-notice-error">
            {errorGuardado}
          </p>
        )}

        <div className={`org-layout${puedeEscribir ? '' : ' org-layout--readonly'}`}>
          <section className="org-list" aria-labelledby="org-list-title">
            <div className="org-list-head">
              <div>
                <p className="eyebrow">Directorio</p>
                <h2 id="org-list-title" className="display-sm">
                  Organizaciones registradas
                </h2>
              </div>
              <span className="badge-chip">{pagina?.totalElements ?? 0} registros</span>
            </div>

            {cargando && (
              <p role="status" className="org-loading">
                <span className="loading-dot" aria-hidden="true" />
                Cargando organizaciones…
              </p>
            )}
            {errorLista && (
              <p role="alert" className="org-notice org-notice-error">
                {errorLista}
              </p>
            )}

            {!cargando && !errorLista && contenido.length === 0 && (
              <div className="empty-state org-empty">
                <p className="eyebrow">Sin registros</p>
                <h3 className="display-sm">No hay organizaciones registradas.</h3>
                <p>
                  Cuando se cree la primera organización aparecerá aquí con su tamaño de
                  equipo, perfil objetivo y estado.
                </p>
              </div>
            )}

            {!cargando && !errorLista && contenido.length > 0 && (
              <div className="table-scroll">
                <table className="data-table">
                  <caption>Organizaciones registradas</caption>
                  <thead>
                    <tr>
                      <th scope="col">Nombre</th>
                      <th scope="col">Tamaño del equipo</th>
                      <th scope="col">Perfil objetivo</th>
                      <th scope="col">Estado</th>
                      {puedeEscribir && <th scope="col">Acciones</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {contenido.map((organization) => (
                      <tr key={organization.id}>
                        <td className="cell-name">{organization.name}</td>
                        <td>{organization.teamSize}</td>
                        <td>
                          <span className="badge-chip">{organization.targetProfile}</span>
                        </td>
                        <td>
                          <span
                            className={`status-pill ${
                              organization.active ? 'is-active' : 'is-inactive'
                            }`}
                          >
                            {organization.active ? 'Activa' : 'Inactiva'}
                          </span>
                        </td>
                        {puedeEscribir && (
                          <td>
                            <div className="row-actions">
                              <button
                                type="button"
                                className="button button-outline-dark button-sm"
                                onClick={() => editar(organization)}
                              >
                                Editar
                              </button>
                              {esAdministrador && organization.active && (
                                <button
                                  type="button"
                                  className="button button-outline-red button-sm"
                                  onClick={() => void desactivar(organization)}
                                >
                                  Desactivar
                                </button>
                              )}
                            </div>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            <nav aria-label="Paginación de organizaciones" className="pagination">
              <button
                type="button"
                className="button button-outline-dark button-sm"
                onClick={() => setPage((valor) => Math.max(0, valor - 1))}
                disabled={page <= 0}
              >
                Anterior
              </button>
              <span className="pagination-info">
                Página {page + 1} de {Math.max(totalPages, 1)}
              </span>
              <button
                type="button"
                className="button button-outline-dark button-sm"
                onClick={() => setPage((valor) => valor + 1)}
                disabled={totalPages === 0 || page >= totalPages - 1}
              >
                Siguiente
              </button>
            </nav>
          </section>

          {puedeEscribir && (
            <form
              className="org-form-card"
              aria-label={editando ? 'Editar organización' : 'Crear organización'}
              onSubmit={enviar}
              noValidate
            >
              <div className="org-form-head">
                <p className="eyebrow">{editando ? 'Edición' : 'Registro'}</p>
                <h2 className="display-sm">
                  {editando ? 'Editar organización' : 'Nueva organización'}
                </h2>
                <p>
                  {editando
                    ? 'Actualiza los datos y guarda los cambios verificados por el servidor.'
                    : 'Registra una organización o proyecto para iniciar su evaluación.'}
                </p>
              </div>

              <div className="field">
                <label className="field-label" htmlFor="organization-name">
                  Nombre
                </label>
                <input
                  id="organization-name"
                  name="name"
                  type="text"
                  value={formulario.name}
                  maxLength={400}
                  placeholder="Nombre de la organización"
                  onChange={(evento) =>
                    setFormulario({ ...formulario, name: evento.target.value })
                  }
                />
                {errores.name && (
                  <p role="alert" className="field-error">
                    {errores.name}
                  </p>
                )}
              </div>

              <div className="field">
                <label className="field-label" htmlFor="organization-team-size">
                  Tamaño del equipo
                </label>
                <input
                  id="organization-team-size"
                  name="teamSize"
                  type="number"
                  inputMode="numeric"
                  step="1"
                  min="1"
                  max="10000"
                  value={formulario.teamSize}
                  placeholder="Número de integrantes"
                  onChange={(evento) =>
                    setFormulario({ ...formulario, teamSize: evento.target.value })
                  }
                />
                {errores.teamSize && (
                  <p role="alert" className="field-error">
                    {errores.teamSize}
                  </p>
                )}
              </div>

              <div className="field">
                <label className="field-label" htmlFor="organization-target-profile">
                  Perfil objetivo
                </label>
                <select
                  id="organization-target-profile"
                  name="targetProfile"
                  value={formulario.targetProfile}
                  onChange={(evento) =>
                    setFormulario({
                      ...formulario,
                      targetProfile: evento.target.value as TargetProfile,
                    })
                  }
                >
                  {TARGET_PROFILES.map((perfil) => (
                    <option key={perfil} value={perfil}>
                      {perfil}
                    </option>
                  ))}
                </select>
                {errores.targetProfile && (
                  <p role="alert" className="field-error">
                    {errores.targetProfile}
                  </p>
                )}
              </div>

              <div className="org-form-actions">
                <button
                  type="submit"
                  className="button button-primary"
                  disabled={guardando}
                >
                  {guardando ? 'Guardando…' : editando ? 'Guardar cambios' : 'Crear organización'}
                </button>
                {editando && (
                  <button
                    type="button"
                    className="button button-outline-dark"
                    onClick={limpiarFormulario}
                  >
                    Cancelar
                  </button>
                )}
              </div>
            </form>
          )}
        </div>
      </section>
    </div>
  )
}
