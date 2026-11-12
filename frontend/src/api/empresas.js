import api from './api'

export async function consultarMinhaEmpresa() {
  const resposta = await api.get('/api/empresas/me')
  return resposta.data
}

export async function atualizarMinhaEmpresa(dados) {
  const resposta = await api.patch('/api/empresas/me', dados)
  return resposta.data
}
