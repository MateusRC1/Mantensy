import api from './api'

export async function buscarMinhaEmpresa() {
  const resposta = await api.get('/api/empresas/me')
  return resposta.data
}
