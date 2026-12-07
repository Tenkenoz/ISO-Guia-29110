import { expect, test, vi } from 'vitest'
import { demoHabilitado, iniciarSesion } from './authService'

test.each([
  [true, undefined, true],
  [true, 'false', false],
  [true, '', false],
  [false, undefined, false],
  [false, 'false', false],
  [false, '1', false],
  [false, 'TRUE', false],
  [false, '', false],
  [false, 'true', true],
] as const)('config DEV=%s, opción=%s => demo=%s', (dev, opcion, esperado) => {
  vi.stubEnv('DEV', dev)
  vi.stubEnv('VITE_ENABLE_DEMO_AUTH', opcion)
  expect(demoHabilitado()).toBe(esperado)
})

test('activación explícita permite demo en producción', async () => {
  vi.stubEnv('DEV', false)
  vi.stubEnv('VITE_ENABLE_DEMO_AUTH', 'true')
  await expect(iniciarSesion('admin@iso-guia.test', 'demo1234'))
    .resolves.toMatchObject({ token: 'token-simulado', usuario: { rol: 'ADMINISTRADOR' } })
})

test('desactivación explícita rechaza login también en desarrollo', async () => {
  vi.stubEnv('VITE_ENABLE_DEMO_AUTH', 'false')
  await expect(iniciarSesion('admin@iso-guia.test', 'demo1234'))
    .rejects.toThrow('Inicio de sesión demo desactivado')
})

test('normaliza espacios y mayúsculas del correo sin modificar contraseña', async () => {
  await expect(iniciarSesion(' ADMIN@ISO-GUIA.TEST ', 'demo1234'))
    .resolves.toMatchObject({ usuario: { rol: 'ADMINISTRADOR' } })
  await expect(iniciarSesion('admin@iso-guia.test', ' demo1234 '))
    .rejects.toThrow('Correo o contraseña incorrectos')
})

test('producción no acepta login demo sin activación explícita', async () => {
  vi.stubEnv('DEV', false)
  vi.stubEnv('VITE_ENABLE_DEMO_AUTH', undefined)
  await expect(iniciarSesion('admin@iso-guia.test', 'demo1234'))
    .rejects.toThrow('Inicio de sesión demo desactivado')
})
