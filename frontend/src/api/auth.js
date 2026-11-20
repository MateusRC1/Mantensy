import { apiPublica } from './api'

export async function confirmarEmail(token) {
  await apiPublica.post('/api/auth/confirmar-email', { token })
}

export async function reenviarConfirmacao(email) {
  const resposta = await apiPublica.post('/api/auth/reenviar-confirmacao', { email })
  return resposta.data
}
