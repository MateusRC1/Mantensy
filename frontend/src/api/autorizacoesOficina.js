import api from './api'

export async function gerarAutorizacaoOficina(veiculoId) {
  const resposta = await api.post(`/api/veiculos/${veiculoId}/autorizacoes-oficina`)
  return resposta.data
}

export async function validarCodigoAutorizacao(codigo) {
  const resposta = await api.post('/api/autorizacoes-oficina/validar', { codigo })
  return resposta.data
}

export async function consultarHistoricoAutorizado(codigo) {
  const resposta = await api.post('/api/autorizacoes-oficina/historico', { codigo })
  return resposta.data
}
