import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { MODULOS } from './auth/permisos'
import { ProtectedRoute } from './auth/ProtectedRoute'
import { Layout } from './layout/Layout'
import { InicioPage } from './pages/InicioPage'
import { LoginPage } from './pages/LoginPage'
import { ModuloPage } from './pages/ModuloPage'
import { OrganizationsPage } from './organizations/OrganizationsPage'
import { LibraryPage } from './library/LibraryPage'
import { StandardPartPage } from './library/StandardPartPage'
import { NoAutorizadoPage } from './pages/NoAutorizadoPage'
import { NoEncontradaPage } from './pages/NoEncontradaPage'
import { EvaluationsPage } from './assessments/EvaluationsPage'
import { DashboardPage } from './dashboard/DashboardPage'

const moduloBiblioteca = MODULOS.find((modulo) => modulo.ruta === '/biblioteca')
const moduloEvaluaciones = MODULOS.find((modulo) => modulo.ruta === '/evaluaciones')
const moduloTablero = MODULOS.find((modulo) => modulo.ruta === '/tablero')

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />

          <Route element={<ProtectedRoute />}>
            <Route element={<Layout />}>
              <Route path="/" element={<InicioPage />} />
              <Route path="/organizaciones" element={<OrganizationsPage />} />
              <Route path="/no-autorizado" element={<NoAutorizadoPage />} />

              <Route element={<ProtectedRoute roles={moduloEvaluaciones?.roles} />}>
                <Route path="/evaluaciones" element={<EvaluationsPage />} />
              </Route>

              <Route element={<ProtectedRoute roles={moduloBiblioteca?.roles} />}>
                <Route path="/biblioteca" element={<LibraryPage />} />
                <Route path="/biblioteca/:codigo" element={<StandardPartPage />} />
              </Route>

              <Route element={<ProtectedRoute roles={moduloTablero?.roles} />}>
                <Route path="/tablero" element={<DashboardPage />} />
              </Route>

              {MODULOS.filter((modulo) => !['/biblioteca', '/evaluaciones', '/tablero'].includes(modulo.ruta)).map((modulo) => (
                <Route key={modulo.ruta} element={<ProtectedRoute roles={modulo.roles} />}>
                  <Route
                    path={modulo.ruta}
                    element={
                      <ModuloPage
                        titulo={modulo.etiqueta}
                        modulos={modulo.modulos}
                        descripcion={modulo.descripcion}
                      />
                    }
                  />
                </Route>
              ))}

              <Route path="*" element={<NoEncontradaPage />} />
            </Route>
          </Route>
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}
