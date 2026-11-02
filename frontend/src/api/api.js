import axios from 'axios'
import { obterToken, removerToken } from './token'

export const EVENTO_SESSAO_EXPIRADA = 'mantensy:sessao-expirada'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080',
  headers: {
    'Content-Type': 'application/json',
  },
})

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

    if (erro.response?.status === 401 && !requisicaoDeLogin && obterToken()) {
      removerToken()
      window.dispatchEvent(new Event(EVENTO_SESSAO_EXPIRADA))
    }

    return Promise.reject(erro)
  },
)

export default api
