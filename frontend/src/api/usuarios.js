import api from './api'

export async function consultarMeuUsuario() {
  const resposta = await api.get('/api/auth/me')
  return resposta.data
}

export async function atualizarNome(dados) {
  const resposta = await api.patch('/api/usuarios/me', dados)
  return resposta.data
}

export async function atualizarEmail(dados) {
  const resposta = await api.patch('/api/usuarios/me/email', dados)
  return resposta.data
}

export async function alterarSenha(dados) {
  await api.patch('/api/usuarios/me/senha', dados)
}

export async function consultarIntegracaoTelegram() {
  const resposta = await api.get('/api/usuarios/me/telegram')
  return resposta.data
}

export async function gerarVinculoTelegram() {
  const resposta = await api.post('/api/usuarios/me/telegram/vinculo')
  return resposta.data
}

export async function desconectarTelegram() {
  await api.delete('/api/usuarios/me/telegram')
}
