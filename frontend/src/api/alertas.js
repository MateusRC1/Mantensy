import api from './api'

export async function listarAlertasPorVeiculo(veiculoId) {
  const resposta = await api.get(`/api/alertas/por-veiculo/${veiculoId}`)
  return resposta.data
}

export async function listarMeusAlertas() {
  const resposta = await api.get('/api/alertas/meus')
  return resposta.data
}
