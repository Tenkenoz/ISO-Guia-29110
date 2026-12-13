import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import {
  createUser,
  listUsers,
  mensajeDeError,
  ROLES,
  setUserStatus,
  updateUser,
} from './adminApi'
import type { AdminUser, Rol } from './adminApi'
import { Aviso, Cargando, ErrorCampo, EstadoVacio } from './AdminFeedback'
import { fechaVisible } from './adminFormat'

interface FormularioUsuario {
  fullName: string
  email: string
  role: Rol
  password: string
  active: boolean
}

const FORMULARIO_VACIO: FormularioUsuario = {
  fullName: '',
  email: '',
  role: 'CONSULTOR',
  password: '',
  active: true,
}

function validar(formulario: FormularioUsuario, creando: boolean): Record<string, string> {
  const errores: Record<string, string> = {}
  if (!formulario.fullName.trim()) errores.fullName = 'El nombre completo es obligatorio.'
  if (!formulario.email.trim()) {
    errores.email = 'El correo es obligatorio.'
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formulario.email.trim())) {
    errores.email = 'El correo no tiene un formato válido.'
  }
  if (!ROLES.includes(formulario.role)) errores.role = 'El rol es obligatorio.'
  const password = formulario.password.trim()
  if (creando && !password) {
    errores.password = 'La contraseña inicial es obligatoria.'
  } else if (password && password.length < 12) {
    errores.password = 'La contraseña debe tener al menos 12 caracteres.'
  }
  return errores
}

export function UsersPanel() {
  const [q, setQ] = useState('')
  const [qAplicada, setQAplicada] = useState('')
  const [rol, setRol] = useState<Rol | ''>('')
  const [estado, setEstado] = useState<'todos' | 'activos' | 'inactivos'>('todos')
  const [recarga, setRecarga] = useState(0)
  const [usuarios, setUsuarios] = useState<AdminUser[]>([])
  const [total, setTotal] = useState(0)
  const [cargando, setCargando] = useState(true)
  const [errorLista, setErrorLista] = useState('')
  const [aviso, setAviso] = useState('')
  const [errorGuardado, setErrorGuardado] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [editando, setEditando] = useState<AdminUser | null>(null)
  const [formulario, setFormulario] = useState<FormularioUsuario>(FORMULARIO_VACIO)
  const [errores, setErrores] = useState<Record<string, string>>({})

  useEffect(() => {
    let activo = true
    setCargando(true)
    setErrorLista('')
    void listUsers({
      q: qAplicada,
      role: rol,
      active: estado === 'todos' ? null : estado === 'activos',
      size: 100,
    })
      .then((pagina) => {
        if (!activo) return
        setUsuarios(pagina.content)
        setTotal(pagina.totalElements)
        setCargando(false)
      })
      .catch((error: unknown) => {
        if (!activo) return
        setUsuarios([])
        setErrorLista(mensajeDeError(error))
        setCargando(false)
      })
    return () => {
      activo = false
    }
  }, [qAplicada, rol, estado, recarga])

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

  function editar(usuario: AdminUser) {
    setEditando(usuario)
    setFormulario({
      fullName: usuario.fullName,
      email: usuario.email,
      role: usuario.role,
      password: '',
      active: usuario.active,
    })
    setErrores({})
    setErrorGuardado('')
    setAviso('')
  }

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setAviso('')
    setErrorGuardado('')
    const encontrados = validar(formulario, !editando)
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) return

    setGuardando(true)
    try {
      if (editando) {
        await updateUser(editando.id, {
          fullName: formulario.fullName.trim(),
          email: formulario.email.trim(),
          role: formulario.role,
          newPassword: formulario.password.trim() || undefined,
          active: formulario.active,
        })
        setAviso(`Usuario «${formulario.email.trim()}» actualizado y verificado en el servidor.`)
        setEditando(null)
      } else {
        await createUser({
          fullName: formulario.fullName.trim(),
          email: formulario.email.trim(),
          role: formulario.role,
          password: formulario.password,
        })
        setAviso(`Usuario «${formulario.email.trim()}» creado con contraseña cifrada en el servidor.`)
      }
      setFormulario(FORMULARIO_VACIO)
      setRecarga((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    } finally {
      setGuardando(false)
    }
  }

  async function alternarEstado(usuario: AdminUser) {
    setAviso('')
    setErrorGuardado('')
    try {
      await setUserStatus(usuario.id, !usuario.active)
      setAviso(
        `Usuario «${usuario.email}» ${usuario.active ? 'desactivado' : 'reactivado'} y verificado en el servidor.`,
      )
      if (editando?.id === usuario.id) {
        setFormulario((actual) => ({ ...actual, active: !usuario.active }))
      }
      setRecarga((valor) => valor + 1)
    } catch (error) {
      setErrorGuardado(mensajeDeError(error))
    }
  }

  return (
    <div className="admin-panel">
      <div className="admin-toolbar">
        <form role="search" aria-label="Filtrar usuarios" onSubmit={buscar} noValidate>
          <div className="field admin-search-field">
            <label className="field-label" htmlFor="admin-user-q">
              Buscar por nombre o correo
            </label>
            <input
              id="admin-user-q"
              name="q"
              type="search"
              value={q}
              maxLength={120}
              placeholder="nombre@dominio.com"
              onChange={(evento) => setQ(evento.target.value)}
            />
          </div>
          <div className="field admin-filter-field">
            <label className="field-label" htmlFor="admin-user-role">
              Rol
            </label>
            <select
              id="admin-user-role"
              value={rol}
              onChange={(evento) => setRol(evento.target.value as Rol | '')}
            >
              <option value="">Todos</option>
              {ROLES.map((valor) => (
                <option key={valor} value={valor}>
                  {valor}
                </option>
              ))}
            </select>
          </div>
          <div className="field admin-filter-field">
            <label className="field-label" htmlFor="admin-user-state">
              Estado
            </label>
            <select
              id="admin-user-state"
              value={estado}
              onChange={(evento) => setEstado(evento.target.value as typeof estado)}
            >
              <option value="todos">Todos</option>
              <option value="activos">Activos</option>
              <option value="inactivos">Inactivos</option>
            </select>
          </div>
          <button type="submit" className="button button-primary button-sm">
            Buscar
          </button>
        </form>
      </div>

      {aviso && <Aviso tipo="exito">{aviso}</Aviso>}
      {errorGuardado && <Aviso tipo="error">{errorGuardado}</Aviso>}

      <div className="admin-layout">
        <section className="admin-list" aria-labelledby="admin-user-list-title">
          <div className="admin-list-head">
            <div>
              <p className="eyebrow">Directorio</p>
              <h2 id="admin-user-list-title" className="display-sm">
                Usuarios registrados
              </h2>
            </div>
            <span className="badge-chip">{total} registros</span>
          </div>

          {cargando && <Cargando>Cargando usuarios…</Cargando>}
          {errorLista && <Aviso tipo="error">{errorLista}</Aviso>}
          {!cargando && !errorLista && usuarios.length === 0 && (
            <EstadoVacio titulo="No hay usuarios que coincidan.">
              Ajusta los filtros o crea el primer usuario con el formulario.
            </EstadoVacio>
          )}

          {!cargando && !errorLista && usuarios.length > 0 && (
            <div className="table-scroll">
              <table className="data-table">
                <caption>Usuarios registrados y su rol vigente</caption>
                <thead>
                  <tr>
                    <th scope="col">Nombre</th>
                    <th scope="col">Correo</th>
                    <th scope="col">Rol</th>
                    <th scope="col">Estado</th>
                    <th scope="col">Último acceso</th>
                    <th scope="col">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {usuarios.map((usuario) => (
                    <tr key={usuario.id}>
                      <td className="cell-name">{usuario.fullName}</td>
                      <td>{usuario.email}</td>
                      <td>
                        <span className="badge-chip">{usuario.role}</span>
                      </td>
                      <td>
                        <span className={`status-pill ${usuario.active ? 'is-active' : 'is-inactive'}`}>
                          {usuario.active ? 'Activo' : 'Inactivo'}
                        </span>
                      </td>
                      <td>{fechaVisible(usuario.lastLoginAt)}</td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="button button-outline-dark button-sm"
                            onClick={() => editar(usuario)}
                          >
                            Editar
                          </button>
                          <button
                            type="button"
                            className="button button-outline-red button-sm"
                            onClick={() => void alternarEstado(usuario)}
                          >
                            {usuario.active ? 'Desactivar' : 'Reactivar'}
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
            El servidor impide que un administrador se quite su propio rol o desactive su cuenta.
            Ocultar o mostrar botones no sustituye esa autorización.
          </p>
        </section>

        <form
          className="admin-form"
          aria-label={editando ? 'Editar usuario' : 'Crear usuario'}
          onSubmit={enviar}
          noValidate
        >
          <div className="admin-form-head">
            <p className="eyebrow">{editando ? 'Edición' : 'Alta'}</p>
            <h2 className="display-sm">{editando ? 'Editar usuario' : 'Nuevo usuario'}</h2>
            <p>
              {editando
                ? 'Deja la contraseña vacía para conservarla; si la escribes se cifra de nuevo.'
                : 'La contraseña se cifra con BCrypt en el servidor y nunca se devuelve en la API.'}
            </p>
          </div>

          <div className="field">
            <label className="field-label" htmlFor="admin-user-name">
              Nombre completo
            </label>
            <input
              id="admin-user-name"
              name="fullName"
              type="text"
              autoComplete="name"
              value={formulario.fullName}
              aria-invalid={Boolean(errores.fullName)}
              aria-describedby={errores.fullName ? 'admin-user-name-error' : undefined}
              onChange={(evento) => setFormulario({ ...formulario, fullName: evento.target.value })}
            />
            {errores.fullName && <ErrorCampo id="admin-user-name-error">{errores.fullName}</ErrorCampo>}
          </div>

          <div className="field">
            <label className="field-label" htmlFor="admin-user-email">
              Correo
            </label>
            <input
              id="admin-user-email"
              name="email"
              type="email"
              autoComplete="email"
              value={formulario.email}
              aria-invalid={Boolean(errores.email)}
              aria-describedby={errores.email ? 'admin-user-email-error' : undefined}
              onChange={(evento) => setFormulario({ ...formulario, email: evento.target.value })}
            />
            {errores.email && <ErrorCampo id="admin-user-email-error">{errores.email}</ErrorCampo>}
          </div>

          <div className="field">
            <label className="field-label" htmlFor="admin-user-role-form">
              Rol asignado
            </label>
            <select
              id="admin-user-role-form"
              value={formulario.role}
              onChange={(evento) => setFormulario({ ...formulario, role: evento.target.value as Rol })}
            >
              {ROLES.map((valor) => (
                <option key={valor} value={valor}>
                  {valor}
                </option>
              ))}
            </select>
            {errores.role && <ErrorCampo id="admin-user-role-error">{errores.role}</ErrorCampo>}
          </div>

          <div className="field">
            <label className="field-label" htmlFor="admin-user-password">
              {editando ? 'Nueva contraseña (opcional)' : 'Contraseña inicial'}
            </label>
            <input
              id="admin-user-password"
              name="password"
              type="password"
              autoComplete="new-password"
              value={formulario.password}
              minLength={12}
              aria-invalid={Boolean(errores.password)}
              aria-describedby="admin-user-password-help"
              onChange={(evento) => setFormulario({ ...formulario, password: evento.target.value })}
            />
            <p id="admin-user-password-help" className="admin-help">
              Mínimo 12 caracteres. No se muestra ni se registra en la auditoría.
            </p>
            {errores.password && <ErrorCampo id="admin-user-password-error">{errores.password}</ErrorCampo>}
          </div>

          {editando && (
            <label className="check-field" htmlFor="admin-user-active">
              <input
                id="admin-user-active"
                type="checkbox"
                checked={formulario.active}
                onChange={(evento) => setFormulario({ ...formulario, active: evento.target.checked })}
              />
              <span>Cuenta activa</span>
            </label>
          )}

          <div className="admin-form-actions">
            <button type="submit" className="button button-primary" disabled={guardando}>
              {guardando ? 'Guardando…' : editando ? 'Guardar cambios' : 'Crear usuario'}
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
