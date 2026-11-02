import axios from 'axios'
import { obterToken } from './token'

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

export default api
