import api from './api'

export async function buscarIndicadoresProprietario() {
  const resposta = await api.get('/api/indicadores/proprietario')
  return resposta.data
}
