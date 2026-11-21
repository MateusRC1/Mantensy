export const TAMANHO_MAXIMO_FOTO_VEICULO = 5 * 1024 * 1024

const TIPOS_PERMITIDOS = new Set(['image/jpeg', 'image/png'])

export function validarArquivoFotoVeiculo(arquivo) {
  if (!arquivo) return 'Selecione uma imagem.'

  if (!TIPOS_PERMITIDOS.has(arquivo.type)) {
    return 'Selecione uma imagem JPEG ou PNG.'
  }

  if (arquivo.size <= 0) {
    return 'A imagem selecionada está vazia.'
  }

  if (arquivo.size > TAMANHO_MAXIMO_FOTO_VEICULO) {
    return 'A imagem deve possuir no máximo 5 MB.'
  }

  return ''
}

export function obterMensagemErroFoto(falha, acao = 'enviar') {
  if (!falha?.response) {
    return `Não foi possível conectar ao servidor para ${acao} a foto.`
  }

  const { status, data } = falha.response

  if (status === 400) return data?.mensagem || 'A imagem selecionada é inválida.'
  if (status === 401) return 'Sua sessão expirou. Entre novamente para continuar.'
  if (status === 403) return 'Você não possui permissão para acessar a foto deste veículo.'
  if (status === 404) return 'A foto deste veículo não foi encontrada.'
  if (status === 413) return 'A imagem deve possuir no máximo 5 MB.'
  if (status === 500) return `O servidor não conseguiu ${acao} a foto. Tente novamente.`

  return `Não foi possível ${acao} a foto. Tente novamente.`
}
