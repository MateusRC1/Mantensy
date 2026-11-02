import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import CarregamentoPagina from '../components/CarregamentoPagina'
import RotaProtegida, { obterRotaInicial } from '../components/RotaProtegida'
import { useAuth } from '../contexts/AuthContext'

const EmpresaLayout = lazy(() => import('../layouts/EmpresaLayout'))
const ProprietarioLayout = lazy(() => import('../layouts/ProprietarioLayout'))
const EmpresaHomePage = lazy(() => import('../pages/EmpresaHomePage'))
const LoginPage = lazy(() => import('../pages/LoginPage'))
const ProprietarioHomePage = lazy(() => import('../pages/ProprietarioHomePage'))

function RotaLogin() {
  const { usuario, autenticado, loading } = useAuth()

  if (loading) {
    return <CarregamentoPagina />
  }

  if (autenticado) {
    return <Navigate to={obterRotaInicial(usuario.tipoUsuario)} replace />
  }

  return <LoginPage />
}

function RedirecionamentoPadrao() {
  const { usuario, autenticado, loading } = useAuth()

  if (loading) {
    return <CarregamentoPagina />
  }

  return <Navigate to={autenticado ? obterRotaInicial(usuario.tipoUsuario) : '/login'} replace />
}

export default function AppRoutes() {
  return (
    <Suspense fallback={<CarregamentoPagina />}>
      <Routes>
        <Route path="/login" element={<RotaLogin />} />

        <Route element={<RotaProtegida tipoPermitido="PROPRIETARIO" />}>
          <Route path="/proprietario" element={<ProprietarioLayout />}>
            <Route index element={<ProprietarioHomePage />} />
          </Route>
        </Route>

        <Route element={<RotaProtegida tipoPermitido="EMPRESA" />}>
          <Route path="/empresa" element={<EmpresaLayout />}>
            <Route index element={<EmpresaHomePage />} />
          </Route>
        </Route>

        <Route path="*" element={<RedirecionamentoPadrao />} />
      </Routes>
    </Suspense>
  )
}
