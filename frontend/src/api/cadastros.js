import { apiPublica } from './api'

export async function cadastrarUsuario(dados) {
  const resposta = await apiPublica.post('/api/cadastros', dados)
  return resposta.data
}
