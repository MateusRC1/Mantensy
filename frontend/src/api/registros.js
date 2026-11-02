import api from './api'

export async function listarRegistrosPorVeiculo(veiculoId) {
  const resposta = await api.get(`/api/registros/por-veiculo/${veiculoId}`)
  return resposta.data
}

export async function buscarRegistroPorId(id) {
  const resposta = await api.get(`/api/registros/${id}`)
  return resposta.data
}
