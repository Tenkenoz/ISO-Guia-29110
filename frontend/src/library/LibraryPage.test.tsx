import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { expect, test } from 'vitest'
import { LibraryPage } from './LibraryPage'
import { PARTES_BIBLIOTECA } from './catalogo'
import { StandardPartPage } from './StandardPartPage'

function renderBiblioteca(ruta = '/biblioteca') {
  return render(
    <MemoryRouter initialEntries={[ruta]}>
      <Routes>
        <Route path="/biblioteca" element={<LibraryPage />} />
        <Route path="/biblioteca/:codigo" element={<StandardPartPage />} />
      </Routes>
    </MemoryRouter>,
  )
}

test('muestra los cuatro grupos y las 14 partes del índice general', () => {
  renderBiblioteca()

  expect(screen.getByRole('heading', { name: 'Biblioteca' })).toBeInTheDocument()

  const catalogo = screen.getByRole('region', { name: 'Capítulos y partes' })
  for (const grupo of ['Visión general', 'Perfiles', 'Evaluación y certificación', 'Guías']) {
    expect(
      within(catalogo).getByRole('heading', { name: grupo, level: 3 }),
    ).toBeInTheDocument()
  }

  for (const parte of PARTES_BIBLIOTECA) {
    expect(within(catalogo).getByText(parte.codigo)).toBeInTheDocument()
  }
})

test('el mapa de la familia enlaza las 14 partes', () => {
  renderBiblioteca()

  const mapa = screen.getByRole('region', { name: 'Una familia, cuatro grupos' })
  const enlaces = within(mapa).getAllByRole('link')

  expect(enlaces).toHaveLength(PARTES_BIBLIOTECA.length)
  for (const parte of PARTES_BIBLIOTECA) {
    expect(
      within(mapa).getByRole('link', {
        name: new RegExp(`Abrir ${parte.codigo}:`, 'i'),
      }),
    ).toHaveAttribute('href', `/biblioteca/${parte.codigo}`)
  }
})

test('el buscador filtra por palabra clave y muestra el conteo', async () => {
  const usuario = userEvent.setup()
  renderBiblioteca()

  await usuario.type(screen.getByLabelText(/buscar en la biblioteca/i), 'glosario')

  const catalogo = screen.getByRole('region', { name: 'Capítulos y partes' })
  expect(within(catalogo).getByText('29110-1-2')).toBeInTheDocument()
  expect(within(catalogo).queryByText('29110-1-1')).not.toBeInTheDocument()

  const mapa = screen.getByRole('region', { name: 'Coincidencias en la familia' })
  expect(within(mapa).getAllByRole('link')).toHaveLength(1)
  expect(within(mapa).getByRole('link', { name: /Abrir 29110-1-2:/i })).toBeInTheDocument()
  expect(screen.getByRole('status')).toHaveTextContent(/1 parte para/i)
})

test('muestra un estado vacío y permite limpiar la búsqueda', async () => {
  const usuario = userEvent.setup()
  renderBiblioteca()

  const campo = screen.getByLabelText(/buscar en la biblioteca/i)
  await usuario.type(campo, 'zzzz')

  const catalogo = screen.getByRole('region', { name: 'Capítulos y partes' })
  expect(within(catalogo).getByText(/No encontramos partes para/i)).toBeInTheDocument()

  await usuario.click(within(catalogo).getByRole('button', { name: /limpiar búsqueda/i }))

  expect(within(catalogo).getByText('29110-1-1')).toBeInTheDocument()
  expect(campo).toHaveValue('')
})

test('un nodo del mapa abre la ficha y permite volver a la biblioteca', async () => {
  const usuario = userEvent.setup()
  renderBiblioteca()

  const mapa = screen.getByRole('region', { name: 'Una familia, cuatro grupos' })
  await usuario.click(within(mapa).getByRole('link', { name: /Abrir 29110-1-1:/i }))

  expect(screen.getByRole('heading', { name: 'Visión general' })).toBeInTheDocument()
  expect(screen.getAllByText('29110-1-1').length).toBeGreaterThan(0)

  await usuario.click(screen.getByRole('link', { name: /volver a la biblioteca/i }))
  expect(screen.getByRole('heading', { name: 'Biblioteca' })).toBeInTheDocument()
})

test('un código inexistente muestra la página 404', () => {
  renderBiblioteca('/biblioteca/29110-9-9')

  expect(screen.getByRole('heading', { name: 'Página no encontrada (404)' })).toBeInTheDocument()
})
