const CHAVE_TOKEN = 'mantensy_token'

export function obterToken() {
  return localStorage.getItem(CHAVE_TOKEN)
}

export function salvarToken(token) {
  localStorage.setItem(CHAVE_TOKEN, token)
}

export function removerToken() {
  localStorage.removeItem(CHAVE_TOKEN)
}
