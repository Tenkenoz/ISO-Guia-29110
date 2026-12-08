import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { useAuth } from '../auth/useAuth'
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
    <section>
      <h1>Organizaciones</h1>
      <p>
        Registre y consulte las organizaciones o proyectos que se evaluarán. Los
        consultores acceden en modo lectura; la baja lógica conserva el historial.
      </p>

      <form role="search" aria-label="Filtrar organizaciones" onSubmit={buscar} noValidate>
        <label htmlFor="organization-search">Buscar</label>
        <input
          id="organization-search"
          name="q"
          type="search"
          value={q}
          maxLength={120}
          onChange={(evento) => setQ(evento.target.value)}
        />
        <button type="submit">Buscar</button>
      </form>

      {esAdministrador && (
        <label htmlFor="organization-include-inactive">
          <input
            id="organization-include-inactive"
            name="includeInactive"
            type="checkbox"
            checked={includeInactive}
            onChange={(evento) => {
              setIncludeInactive(evento.target.checked)
              setPage(0)
            }}
          />{' '}
          Incluir inactivas
        </label>
      )}

      {aviso && <p role="status">{aviso}</p>}
      {errorGuardado && <p role="alert">{errorGuardado}</p>}

      {cargando && <p role="status">Cargando organizaciones…</p>}
      {errorLista && <p role="alert">{errorLista}</p>}

      {!cargando && !errorLista && contenido.length === 0 && (
        <p>No hay organizaciones registradas.</p>
      )}

      {!cargando && !errorLista && contenido.length > 0 && (
        <table>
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
                <td>{organization.name}</td>
                <td>{organization.teamSize}</td>
                <td>{organization.targetProfile}</td>
                <td>{organization.active ? 'Activa' : 'Inactiva'}</td>
                {puedeEscribir && (
                  <td>
                    <button type="button" onClick={() => editar(organization)}>
                      Editar
                    </button>
                    {esAdministrador && organization.active && (
                      <button type="button" onClick={() => void desactivar(organization)}>
                        Desactivar
                      </button>
                    )}
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      )}

      <nav aria-label="Paginación de organizaciones">
        <button type="button" onClick={() => setPage((valor) => Math.max(0, valor - 1))} disabled={page <= 0}>
          Anterior
        </button>
        <span>
          Página {page + 1} de {Math.max(totalPages, 1)}
        </span>
        <button
          type="button"
          onClick={() => setPage((valor) => valor + 1)}
          disabled={totalPages === 0 || page >= totalPages - 1}
        >
          Siguiente
        </button>
      </nav>

      {puedeEscribir && (
        <form aria-label={editando ? 'Editar organización' : 'Crear organización'} onSubmit={enviar} noValidate>
          <h2>{editando ? 'Editar organización' : 'Nueva organización'}</h2>

          <label htmlFor="organization-name">Nombre</label>
          <input
            id="organization-name"
            name="name"
            type="text"
            value={formulario.name}
            maxLength={400}
            onChange={(evento) => setFormulario({ ...formulario, name: evento.target.value })}
          />
          {errores.name && <p role="alert">{errores.name}</p>}

          <label htmlFor="organization-team-size">Tamaño del equipo</label>
          <input
            id="organization-team-size"
            name="teamSize"
            type="number"
            inputMode="numeric"
            step="1"
            min="1"
            max="10000"
            value={formulario.teamSize}
            onChange={(evento) => setFormulario({ ...formulario, teamSize: evento.target.value })}
          />
          {errores.teamSize && <p role="alert">{errores.teamSize}</p>}

          <label htmlFor="organization-target-profile">Perfil objetivo</label>
          <select
            id="organization-target-profile"
            name="targetProfile"
            value={formulario.targetProfile}
            onChange={(evento) => setFormulario({
              ...formulario,
              targetProfile: evento.target.value as TargetProfile,
            })}
          >
            {TARGET_PROFILES.map((perfil) => (
              <option key={perfil} value={perfil}>{perfil}</option>
            ))}
          </select>
          {errores.targetProfile && <p role="alert">{errores.targetProfile}</p>}

          <div style={{ display: 'flex', gap: '0.5rem', marginTop: '0.75rem' }}>
            <button type="submit" disabled={guardando}>
              {guardando ? 'Guardando…' : editando ? 'Guardar cambios' : 'Crear organización'}
            </button>
            {editando && (
              <button type="button" onClick={limpiarFormulario}>
                Cancelar
              </button>
            )}
          </div>
        </form>
      )}
    </section>
  )
}
