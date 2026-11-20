import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import CarregamentoPagina from '../components/CarregamentoPagina'
import RotaProtegida, { obterRotaInicial } from '../components/RotaProtegida'
import { useAuth } from '../contexts/AuthContext'

const EmpresaLayout = lazy(() => import('../layouts/EmpresaLayout'))
const ProprietarioLayout = lazy(() => import('../layouts/ProprietarioLayout'))
const EmpresaHomePage = lazy(() => import('../pages/EmpresaHomePage'))
const AlertasProprietarioPage = lazy(() => import('../pages/AlertasProprietarioPage'))
const CadastroPage = lazy(() => import('../pages/CadastroPage'))
const ConfirmarEmailPage = lazy(() => import('../pages/ConfirmarEmailPage'))
const HistoricoManutencoesPage = lazy(() => import('../pages/HistoricoManutencoesPage'))
const HistoricoQuilometragemPage = lazy(() => import('../pages/HistoricoQuilometragemPage'))
const IndicadoresProprietarioPage = lazy(() => import('../pages/IndicadoresProprietarioPage'))
const LoginPage = lazy(() => import('../pages/LoginPage'))
const MeuPerfilPage = lazy(() => import('../pages/MeuPerfilPage'))
const MeusVeiculosPage = lazy(() => import('../pages/MeusVeiculosPage'))
const NovaManutencaoEmpresaPage = lazy(() => import('../pages/NovaManutencaoEmpresaPage'))
const ProprietarioHomePage = lazy(() => import('../pages/ProprietarioHomePage'))
const RegistrosEnviadosEmpresaPage = lazy(() => import('../pages/RegistrosEnviadosEmpresaPage'))
const SolicitacoesManutencaoPage = lazy(() => import('../pages/SolicitacoesManutencaoPage'))
const TransferenciasProprietarioPage = lazy(() => import('../pages/TransferenciasProprietarioPage'))
const VeiculoDetalhesPage = lazy(() => import('../pages/VeiculoDetalhesPage'))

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
        <Route path="/cadastro" element={<CadastroPage />} />
        <Route path="/confirmar-email" element={<ConfirmarEmailPage />} />

        <Route element={<RotaProtegida tipoPermitido="PROPRIETARIO" />}>
          <Route path="/proprietario" element={<ProprietarioLayout />}>
            <Route index element={<ProprietarioHomePage />} />
            <Route path="perfil" element={<MeuPerfilPage />} />
            <Route path="veiculos" element={<MeusVeiculosPage />} />
            <Route path="veiculos/:id" element={<VeiculoDetalhesPage />} />
            <Route path="veiculos/:id/manutencoes" element={<HistoricoManutencoesPage />} />
            <Route path="veiculos/:id/quilometragens" element={<HistoricoQuilometragemPage />} />
            <Route path="alertas" element={<AlertasProprietarioPage />} />
            <Route path="solicitacoes" element={<SolicitacoesManutencaoPage />} />
            <Route path="transferencias" element={<TransferenciasProprietarioPage />} />
            <Route path="indicadores" element={<IndicadoresProprietarioPage />} />
          </Route>
        </Route>

        <Route element={<RotaProtegida tipoPermitido="EMPRESA" />}>
          <Route path="/empresa" element={<EmpresaLayout />}>
            <Route index element={<EmpresaHomePage />} />
            <Route path="perfil" element={<MeuPerfilPage />} />
            <Route path="registros" element={<RegistrosEnviadosEmpresaPage />} />
            <Route path="nova-manutencao" element={<NovaManutencaoEmpresaPage />} />
          </Route>
        </Route>

        <Route path="*" element={<RedirecionamentoPadrao />} />
      </Routes>
    </Suspense>
  )
}
