import { useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate } from 'react-router-dom'
import { Speechmark } from '../components/Speechmark'
import { EyeIcon, EyeOffIcon, LockIcon, MailIcon } from '../components/FieldIcons'
import { useAuth } from '../auth/useAuth'
import isoLogo from '../assets/iso-logo.svg'

export function LoginPage() {
  const { sesion, login, cargando, avisoSesion } = useAuth()
  const [correo, setCorreo] = useState('')
  const [contrasena, setContrasena] = useState('')
  const [mostrarContrasena, setMostrarContrasena] = useState(false)
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)

  if (cargando) {
    return (
      <main className="login-loading-page">
        <div className="login-loading-card" role="status">
          <Speechmark size="md" />
          <p>Cargando sesión…</p>
        </div>
      </main>
    )
  }

  if (sesion) {
    return <Navigate to="/" replace />
  }

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    setError('')
    setEnviando(true)
    try {
      await login(correo, contrasena)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'No se pudo iniciar sesión')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <main className="login-page">
      <section className="login-brand-panel">
        <span className="login-orbit login-orbit-1" aria-hidden="true" />
        <span className="login-orbit login-orbit-2" aria-hidden="true" />
        <span className="login-orbit login-orbit-3" aria-hidden="true" />
        <span className="login-orbit login-orbit-4" aria-hidden="true" />
        <span className="login-orbit login-orbit-5" aria-hidden="true" />

        <div className="login-brand">
          <Speechmark size="sm" />
          <span className="brand-copy">
            <span className="brand-name">
              ISO-Guía <span>29110</span>
            </span>
            <span className="brand-sub">Gestión de cumplimiento</span>
          </span>
        </div>

        <div className="login-hero">
          <p className="eyebrow eyebrow-light">Plataforma de evaluación</p>
          <p className="login-display">
            Cumple.
            <br />
            Mide.
            <br />
            <span>Mejora.</span>
          </p>
          <p className="lead lead-on-dark">
            Una guía clara para consultar la norma ISO/IEC 29110, aplicar listas de
            verificación y convertir los resultados en decisiones.
          </p>
        </div>

        <p className="login-brand-foot">ISO/IEC 29110 · Entorno de demostración</p>
      </section>

      <section className="login-form-panel">
        <div className="login-form-stack">
          <img src={isoLogo} alt="ISO" className="login-logo" />

          <form onSubmit={enviar} className="login-card">
            <div className="login-card-head">
              <p className="eyebrow">Acceso</p>
              <h1>ISO-Guía 29110</h1>
              <p className="login-subtitle">Iniciar sesión</p>
            </div>

            <p className="login-intro">Accede con tu cuenta institucional.</p>

            {avisoSesion && (
              <p role="status" className="session-notice">
                {avisoSesion}
              </p>
            )}

            <label className="field">
              <span className="field-label">Correo</span>
              <span className="field-control">
                <MailIcon className="field-icon" />
                <input
                  type="email"
                  value={correo}
                  onChange={(e) => setCorreo(e.target.value)}
                  autoComplete="username"
                  placeholder="nombre@empresa.com"
                  required
                />
              </span>
            </label>

            <label className="field">
              <span className="field-label">Contraseña</span>
              <span className="field-control password-control">
                <LockIcon className="field-icon" />
                <input
                  type={mostrarContrasena ? 'text' : 'password'}
                  value={contrasena}
                  onChange={(e) => setContrasena(e.target.value)}
                  autoComplete="current-password"
                  placeholder="Tu contraseña"
                  required
                />
                <button
                  type="button"
                  className="password-toggle"
                  onClick={() => setMostrarContrasena((valor) => !valor)}
                  aria-label={mostrarContrasena ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                  aria-pressed={mostrarContrasena}
                >
                  {mostrarContrasena ? (
                    <EyeOffIcon className="password-toggle-icon" />
                  ) : (
                    <EyeIcon className="password-toggle-icon" />
                  )}
                </button>
              </span>
            </label>

            {error && (
              <p role="alert" className="form-error">
                {error}
              </p>
            )}

            <button
              type="submit"
              className="button button-primary button-block"
              disabled={enviando}
            >
              {enviando ? 'Ingresando...' : 'Ingresar'}
            </button>

            <p className="login-footnote">
              Acceso reservado al personal autorizado. No introduzcas credenciales reales
              en este entorno de demostración.
            </p>
          </form>
        </div>
      </section>
    </main>
  )
}
