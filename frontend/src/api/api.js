import axios from 'axios'
import { obterToken, removerToken } from './token'

export const EVENTO_SESSAO_EXPIRADA = 'mantensy:sessao-expirada'

const configuracaoBase = {
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080',
  headers: {
    'Content-Type': 'application/json',
  },
}

export const apiPublica = axios.create(configuracaoBase)

const api = axios.create(configuracaoBase)

api.interceptors.request.use((configuracao) => {
  const token = obterToken()

  if (token && configuracao.url !== '/api/auth/login') {
    configuracao.headers.Authorization = `Bearer ${token}`
  }

  return configuracao
})

api.interceptors.response.use(
  (resposta) => resposta,
  (erro) => {
    const requisicaoDeLogin = erro.config?.url === '/api/auth/login'

    const manterSessaoEm401 = erro.config?.manterSessaoEm401 === true
      && erro.response?.data?.mensagem === 'Senha atual inválida.'

    if (erro.response?.status === 401 && !requisicaoDeLogin && !manterSessaoEm401 && obterToken()) {
      removerToken()
      window.dispatchEvent(new Event(EVENTO_SESSAO_EXPIRADA))
    }

    return Promise.reject(erro)
  },
)

export default api
