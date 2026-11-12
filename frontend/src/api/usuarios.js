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
