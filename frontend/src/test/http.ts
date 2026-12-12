// Respuesta HTTP mínima para pruebas: no depende de fetch real ni del backend.
export function respuesta(status: number, cuerpo?: unknown): Response {
  return {
    ok: status >= 200 && status < 300,
    status,
    headers: new Headers(
      cuerpo === undefined ? {} : { 'Content-Type': 'application/json' },
    ),
    json: async () => cuerpo,
    text: async () => (cuerpo === undefined ? '' : JSON.stringify(cuerpo)),
  } as unknown as Response
}

export function usuarioApi(rol: string, correo = 'persona@test') {
  return {
    id: 1,
    fullName: 'Persona de Prueba',
    email: correo,
    role: rol,
  }
}
