import { expect, test } from 'vitest'
import { formatFechaHora } from './fechas'

test('muestra la fecha en hora de Ecuador con formato dd/MM/yyyy HH:mm', () => {
  expect(formatFechaHora('2026-12-09T18:24:00Z')).toBe('09/12/2026 13:24')
})

test('no adelanta el día de una hora nocturna de Ecuador que en UTC ya es el día siguiente', () => {
  expect(formatFechaHora('2026-12-13T01:30:00Z')).toBe('12/12/2026 20:30')
})

test('usa 00 para la medianoche', () => {
  expect(formatFechaHora('2026-12-13T05:00:00Z')).toBe('13/12/2026 00:00')
})

test.each([null, undefined, '', 'no es fecha'])('devuelve null si no hay una fecha válida: %s', (valor) => {
  expect(formatFechaHora(valor)).toBeNull()
})
