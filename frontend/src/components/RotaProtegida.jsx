import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import CarregamentoPagina from './CarregamentoPagina'

const ROTAS_POR_TIPO = {
  PROPRIETARIO: '/proprietario',
  EMPRESA: '/empresa',
}

export function obterRotaInicial(tipoUsuario) {
  return ROTAS_POR_TIPO[tipoUsuario] || '/login'
}

export default function RotaProtegida({ tipoPermitido }) {
  const { usuario, autenticado, loading } = useAuth()

  if (loading) {
    return <CarregamentoPagina />
  }

  if (!autenticado) {
    return <Navigate to="/login" replace />
  }

  if (usuario.tipoUsuario !== tipoPermitido) {
    return <Navigate to={obterRotaInicial(usuario.tipoUsuario)} replace />
  }

  return <Outlet />
}
