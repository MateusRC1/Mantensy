const formatadorNumero = new Intl.NumberFormat('pt-BR')
const formatadorQuantidade = new Intl.NumberFormat('pt-BR', {
  maximumFractionDigits: 3,
})
const formatadorMoeda = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
})
const formatadorData = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
})
const formatadorHora = new Intl.DateTimeFormat('pt-BR', {
  hour: '2-digit',
  minute: '2-digit',
})
const formatadorMesAno = new Intl.DateTimeFormat('pt-BR', {
  month: 'short',
  year: '2-digit',
})

const ORIGENS_QUILOMETRAGEM = {
  ATUALIZACAO_MANUAL: 'Atualização manual',
  ABASTECIMENTO: 'Abastecimento',
  TROCA_OLEO: 'Troca de óleo',
  MANUTENCAO: 'Manutenção',
}

const TIPOS_REGISTRO = {
  ABASTECIMENTO: 'Abastecimento',
  TROCA_OLEO: 'Troca de óleo',
  MANUTENCAO: 'Manutenção',
}

const ORIGENS_REGISTRO = {
  PROPRIETARIO: 'Registrado pelo proprietário',
  EMPRESA: 'Registrado pela empresa',
}

const STATUS_REGISTRO = {
  PENDENTE_APROVACAO: 'Aguardando aprovação',
  APROVADO: 'Aprovado',
  RECUSADO: 'Recusado',
}

const CORES_STATUS_REGISTRO = {
  PENDENTE_APROVACAO: 'warning',
  APROVADO: 'success',
  RECUSADO: 'error',
}

const DESCRICOES_STATUS_REGISTRO = {
  PENDENTE_APROVACAO: 'Aguardando análise do proprietário.',
  APROVADO: 'Aprovado pelo proprietário.',
  RECUSADO: 'Recusado pelo proprietário.',
}

const STATUS_TRANSFERENCIA = {
  PENDENTE: 'Aguardando resposta',
  ACEITA: 'Aceita',
  RECUSADA: 'Recusada',
  CANCELADA: 'Cancelada',
  EXPIRADA: 'Expirada',
}

const CORES_STATUS_TRANSFERENCIA = {
  PENDENTE: 'warning',
  ACEITA: 'success',
  RECUSADA: 'error',
  CANCELADA: 'default',
  EXPIRADA: 'default',
}

const TIPOS_ALERTA = {
  MANUTENCAO_PROXIMA: 'Manutenção próxima',
  MANUTENCAO_VENCIDA: 'Manutenção vencida',
}

const MOTIVOS_ALERTA = {
  QUILOMETRAGEM: 'Quilometragem',
  TEMPO: 'Tempo',
  AMBOS: 'Quilometragem e tempo',
}

const ROTULOS_TIPO_COMBUSTIVEL = {
  GASOLINA: 'Gasolina',
  FLEX: 'Flex',
  DIESEL: 'Diesel',
}

export const TIPOS_COMBUSTIVEL_VEICULO = Object.keys(ROTULOS_TIPO_COMBUSTIVEL)

export function formatarQuilometragem(valor) {
  if (valor == null || valor === '') {
    return 'Quilometragem não informada'
  }

  const quilometragem = Number(valor)

  if (!Number.isFinite(quilometragem)) {
    return 'Quilometragem não informada'
  }

  return `${formatadorNumero.format(quilometragem)} km`
}

export function normalizarCnpj(valor) {
  return String(valor || '').replace(/\D/g, '')
}

export function formatarCnpj(valor) {
  const digitos = normalizarCnpj(valor).slice(0, 14)

  if (digitos.length <= 2) return digitos
  if (digitos.length <= 5) return `${digitos.slice(0, 2)}.${digitos.slice(2)}`
  if (digitos.length <= 8) {
    return `${digitos.slice(0, 2)}.${digitos.slice(2, 5)}.${digitos.slice(5)}`
  }
  if (digitos.length <= 12) {
    return `${digitos.slice(0, 2)}.${digitos.slice(2, 5)}.${digitos.slice(5, 8)}/${digitos.slice(8)}`
  }

  return `${digitos.slice(0, 2)}.${digitos.slice(2, 5)}.${digitos.slice(5, 8)}/${digitos.slice(8, 12)}-${digitos.slice(12)}`
}

export function cnpjValido(valor) {
  const digitos = normalizarCnpj(valor)
  if (digitos.length !== 14 || /^(\d)\1{13}$/.test(digitos)) return false

  function calcularDigito(base, pesos) {
    const soma = base
      .split('')
      .reduce((total, digito, indice) => total + Number(digito) * pesos[indice], 0)
    const resto = soma % 11
    return resto < 2 ? 0 : 11 - resto
  }

  const primeiro = calcularDigito(digitos.slice(0, 12), [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2])
  const segundo = calcularDigito(`${digitos.slice(0, 12)}${primeiro}`, [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2])

  return digitos.endsWith(`${primeiro}${segundo}`)
}

export function formatarDataHora(valor) {
  if (!valor) {
    return 'Data não informada'
  }

  const data = new Date(valor)

  if (Number.isNaN(data.getTime())) {
    return 'Data não informada'
  }

  return `${formatadorData.format(data)} às ${formatadorHora.format(data)}`
}

export function apresentarOrigemQuilometragem(origem) {
  return ORIGENS_QUILOMETRAGEM[origem] || 'Origem não informada'
}

export function formatarMoeda(valor) {
  if (valor == null || !Number.isFinite(Number(valor))) {
    return 'Valor não informado'
  }

  return formatadorMoeda.format(Number(valor))
}

export function formatarQuantidade(valor) {
  if (valor == null || !Number.isFinite(Number(valor))) {
    return 'Quantidade não informada'
  }

  return formatadorQuantidade.format(Number(valor))
}

export function formatarData(valor) {
  if (!valor) return 'Data não informada'

  const dataSomente = /^(\d{4})-(\d{2})-(\d{2})$/.exec(valor)
  const data = dataSomente
    ? new Date(Number(dataSomente[1]), Number(dataSomente[2]) - 1, Number(dataSomente[3]))
    : new Date(valor)

  if (Number.isNaN(data.getTime())) {
    return 'Data não informada'
  }

  return formatadorData.format(data)
}

export function formatarMesAno(ano, mes) {
  if (ano == null || ano === '' || mes == null || mes === '') {
    return 'Período inválido'
  }

  const anoNumerico = Number(ano)
  const mesNumerico = Number(mes)

  if (
    !Number.isInteger(anoNumerico) ||
    anoNumerico < 1000 ||
    !Number.isInteger(mesNumerico) ||
    mesNumerico < 1 ||
    mesNumerico > 12
  ) {
    return 'Período inválido'
  }

  const data = new Date(anoNumerico, mesNumerico - 1, 1)
  return formatadorMesAno.format(data)
}

export function apresentarTipoRegistro(tipo) {
  return TIPOS_REGISTRO[tipo] || 'Tipo não informado'
}

export function apresentarOrigemRegistro(origem) {
  return ORIGENS_REGISTRO[origem] || 'Origem não informada'
}

export function apresentarStatusRegistro(status) {
  return STATUS_REGISTRO[status] || 'Status não informado'
}

export function obterCorStatusRegistro(status) {
  return CORES_STATUS_REGISTRO[status] || 'default'
}

export function apresentarDescricaoStatusRegistro(status) {
  return DESCRICOES_STATUS_REGISTRO[status] || 'Situação não informada.'
}

export function apresentarStatusTransferencia(status) {
  return STATUS_TRANSFERENCIA[status] || 'Status não informado'
}

export function obterCorStatusTransferencia(status) {
  return CORES_STATUS_TRANSFERENCIA[status] || 'default'
}

export function apresentarEmpresaRegistro(registro) {
  if (registro.origem !== 'EMPRESA') return ''
  return registro.nomeFantasiaEmpresa?.trim() || 'Registrado por uma empresa'
}

export function apresentarTipoAlerta(tipo) {
  return TIPOS_ALERTA[tipo] || 'Alerta de manutenção'
}

export function apresentarMotivoAlerta(motivo) {
  return MOTIVOS_ALERTA[motivo] || 'Critério não informado'
}

export function apresentarTipoCombustivel(tipoCombustivel) {
  return ROTULOS_TIPO_COMBUSTIVEL[tipoCombustivel] || 'Não informado'
}
