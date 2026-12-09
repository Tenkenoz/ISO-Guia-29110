import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './auth/AuthContext'
import { MODULOS } from './auth/permisos'
import { ProtectedRoute } from './auth/ProtectedRoute'
import { Layout } from './layout/Layout'
import { InicioPage } from './pages/InicioPage'
import { LoginPage } from './pages/LoginPage'
import { ModuloPage } from './pages/ModuloPage'
import { OrganizationsPage } from './organizations/OrganizationsPage'
import { NoAutorizadoPage } from './pages/NoAutorizadoPage'
import { NoEncontradaPage } from './pages/NoEncontradaPage'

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

              {MODULOS.map((modulo) => (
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
