const formatadorNumero = new Intl.NumberFormat('pt-BR')
const formatadorData = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
})
const formatadorHora = new Intl.DateTimeFormat('pt-BR', {
  hour: '2-digit',
  minute: '2-digit',
})

const ORIGENS_QUILOMETRAGEM = {
  ATUALIZACAO_MANUAL: 'Atualização manual',
  ABASTECIMENTO: 'Abastecimento',
  TROCA_OLEO: 'Troca de óleo',
  MANUTENCAO: 'Manutenção',
}

export function formatarQuilometragem(valor) {
  const quilometragem = Number(valor)

  if (!Number.isFinite(quilometragem)) {
    return 'Quilometragem não informada'
  }

  return `${formatadorNumero.format(quilometragem)} km`
}

export function formatarDataHora(valor) {
  const data = new Date(valor)

  if (Number.isNaN(data.getTime())) {
    return 'Data não informada'
  }

  return `${formatadorData.format(data)} às ${formatadorHora.format(data)}`
}

export function apresentarOrigemQuilometragem(origem) {
  return ORIGENS_QUILOMETRAGEM[origem] || 'Origem não informada'
}
