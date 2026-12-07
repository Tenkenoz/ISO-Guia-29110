export type Rol = 'ADMINISTRADOR' | 'EVALUADOR' | 'CONSULTOR'

export interface Usuario {
  nombre: string
  correo: string
  rol: Rol
}

export interface Sesion {
  token: string
  usuario: Usuario
}

// USUARIOS SIMULADOS: solo para desarrollo, sin backend.
// La futura integración sigue POST /api/v1/auth/login (docs/api/openapi.yaml).
// El endpoint es planificación: aquí no se hacen peticiones HTTP.
const CONTRASENA_DEMO = 'demo1234'

const USUARIOS_DEMO: Usuario[] = [
  { nombre: 'Admin Demo', correo: 'admin@iso-guia.test', rol: 'ADMINISTRADOR' },
  { nombre: 'Evaluador Demo', correo: 'evaluador@iso-guia.test', rol: 'EVALUADOR' },
  { nombre: 'Consultor Demo', correo: 'consultor@iso-guia.test', rol: 'CONSULTOR' },
]

// La opción es pública y solo habilita una demostración, nunca seguridad real.
export function demoHabilitado(): boolean {
  const opcion = import.meta.env.VITE_ENABLE_DEMO_AUTH
  return opcion === 'true' || (opcion === undefined && import.meta.env.DEV)
}

export async function iniciarSesion(
  correo: string,
  contrasena: string,
): Promise<Sesion> {
  if (!demoHabilitado()) {
    throw new Error('Inicio de sesión demo desactivado')
  }
  await new Promise((resolver) => setTimeout(resolver, 500))

  const usuario = USUARIOS_DEMO.find(
    (u) => u.correo === correo.trim().toLowerCase(),
  )
  if (!usuario || contrasena !== CONTRASENA_DEMO) {
    throw new Error('Correo o contraseña incorrectos')
  }
  return { token: 'token-simulado', usuario }
}
