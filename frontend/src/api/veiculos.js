import api from './api'

export async function listarMeusVeiculos() {
  const resposta = await api.get('/api/veiculos/meus')
  return resposta.data
}

export async function buscarVeiculoPorId(id) {
  const resposta = await api.get(`/api/veiculos/${id}`)
  return resposta.data
}

export async function cadastrarVeiculo(dados) {
  const resposta = await api.post('/api/veiculos', dados)
  return resposta.data
}
