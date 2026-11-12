import api from './api'

export async function solicitarTransferencia(dados) {
  const resposta = await api.post('/api/transferencias', dados)
  return resposta.data
}

export async function listarTransferenciasRecebidas() {
  const resposta = await api.get('/api/transferencias/pendentes/recebidas')
  return resposta.data
}

export async function listarTransferenciasPendentesEnviadas() {
  const resposta = await api.get('/api/transferencias/pendentes/enviadas')
  return resposta.data
}

export async function listarTransferenciasEnviadas() {
  const resposta = await api.get('/api/transferencias/enviadas')
  return resposta.data
}

export async function aceitarTransferencia(id) {
  const resposta = await api.patch(`/api/transferencias/${id}/aceitar`)
  return resposta.data
}

export async function recusarTransferencia(id) {
  const resposta = await api.patch(`/api/transferencias/${id}/recusar`)
  return resposta.data
}

export async function cancelarTransferencia(id) {
  const resposta = await api.patch(`/api/transferencias/${id}/cancelar`)
  return resposta.data
}
