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

export async function atualizarVeiculo(id, dados) {
  const resposta = await api.patch(`/api/veiculos/${id}`, dados)
  return resposta.data
}

export async function enviarFotoVeiculo(id, arquivo) {
  const formulario = new FormData()
  formulario.append('foto', arquivo)

  await api.put(`/api/veiculos/${id}/foto`, formulario, {
    headers: { 'Content-Type': undefined },
  })
}

export async function obterFotoVeiculo(id, signal) {
  const resposta = await api.get(`/api/veiculos/${id}/foto`, {
    responseType: 'blob',
    signal,
  })
  return resposta.data
}

export async function removerFotoVeiculo(id) {
  await api.delete(`/api/veiculos/${id}/foto`)
}

export async function atualizarQuilometragem(id, quilometragem) {
  const resposta = await api.patch(`/api/veiculos/${id}/quilometragem`, { quilometragem })
  return resposta.data
}

export async function listarHistoricoQuilometragem(id) {
  const resposta = await api.get(`/api/veiculos/${id}/quilometragens`)
  return resposta.data
}

export async function encerrarPropriedade(id, senhaAtual) {
  await api.patch(
    `/api/veiculos/${id}/encerrar-propriedade`,
    { senhaAtual },
    { manterSessaoEm401: true },
  )
}
