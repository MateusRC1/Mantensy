import api from './api'

export async function listarRegistrosPorVeiculo(veiculoId) {
  const resposta = await api.get(`/api/registros/por-veiculo/${veiculoId}`)
  return resposta.data
}

export async function buscarRegistroPorId(id) {
  const resposta = await api.get(`/api/registros/${id}`)
  return resposta.data
}

export async function cadastrarRegistro(dados) {
  const resposta = await api.post('/api/registros', dados)
  return resposta.data
}

export async function listarRegistrosPendentes() {
  const resposta = await api.get('/api/registros/pendentes/meus')
  return resposta.data
}

export async function listarRegistrosEnviados(status) {
  const configuracao = status ? { params: { status } } : {}
  const resposta = await api.get('/api/registros/enviados/minha-empresa', configuracao)
  return resposta.data
}

export async function aprovarRegistro(id, dados) {
  const resposta = await api.patch(`/api/registros/${id}/aprovar`, dados)
  return resposta.data
}

export async function recusarRegistro(id) {
  const resposta = await api.patch(`/api/registros/${id}/recusar`)
  return resposta.data
}
