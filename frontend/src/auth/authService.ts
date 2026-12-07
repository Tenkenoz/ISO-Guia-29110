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
// Se reemplazan por POST /api/auth/login cuando exista el endpoint.
const CONTRASENA_DEMO = 'demo1234'

const USUARIOS_DEMO: Usuario[] = [
  { nombre: 'Admin Demo', correo: 'admin@iso-guia.test', rol: 'ADMINISTRADOR' },
  { nombre: 'Evaluador Demo', correo: 'evaluador@iso-guia.test', rol: 'EVALUADOR' },
  { nombre: 'Consultor Demo', correo: 'consultor@iso-guia.test', rol: 'CONSULTOR' },
]

export async function iniciarSesion(
  correo: string,
  contrasena: string,
): Promise<Sesion> {
  await new Promise((resolver) => setTimeout(resolver, 500))

  const usuario = USUARIOS_DEMO.find(
    (u) => u.correo === correo.trim().toLowerCase(),
  )
  if (!usuario || contrasena !== CONTRASENA_DEMO) {
    throw new Error('Correo o contraseña incorrectos')
  }
  return { token: 'token-simulado', usuario }
}
