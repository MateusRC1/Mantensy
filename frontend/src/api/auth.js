import { apiPublica } from './api'

export async function confirmarEmail(token) {
  await apiPublica.post('/api/auth/confirmar-email', { token })
}
