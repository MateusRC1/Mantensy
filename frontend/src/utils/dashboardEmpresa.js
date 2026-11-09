const STATUS_PENDENTE = 'PENDENTE_APROVACAO'
const STATUS_APROVADO = 'APROVADO'
const STATUS_RECUSADO = 'RECUSADO'

export function calcularResumoRegistrosEmpresa(registros) {
  return registros.reduce(
    (resumo, registro) => {
      resumo.total += 1

      if (registro.status === STATUS_PENDENTE) resumo.pendentes += 1
      if (registro.status === STATUS_APROVADO) resumo.aprovados += 1
      if (registro.status === STATUS_RECUSADO) resumo.recusados += 1

      return resumo
    },
    { total: 0, pendentes: 0, aprovados: 0, recusados: 0 },
  )
}

export function obterAtividadeRecenteEmpresa(registros, limite = 5) {
  return [...registros]
    .sort((primeiro, segundo) => {
      const dataPrimeiro = new Date(primeiro.data).getTime()
      const dataSegundo = new Date(segundo.data).getTime()
      const instantePrimeiro = Number.isNaN(dataPrimeiro) ? Number.NEGATIVE_INFINITY : dataPrimeiro
      const instanteSegundo = Number.isNaN(dataSegundo) ? Number.NEGATIVE_INFINITY : dataSegundo
      return instanteSegundo - instantePrimeiro
    })
    .slice(0, limite)
}

export function construirRegistrosMensaisEmpresa(registros, referencia = new Date()) {
  const primeiroMes = new Date(referencia.getFullYear(), referencia.getMonth() - 11, 1)
  const meses = Array.from({ length: 12 }, (_, indice) => {
    const data = new Date(primeiroMes.getFullYear(), primeiroMes.getMonth() + indice, 1)
    return {
      ano: data.getFullYear(),
      mes: data.getMonth() + 1,
      quantidade: 0,
    }
  })
  const mesesPorChave = new Map(
    meses.map((item) => [`${item.ano}-${String(item.mes).padStart(2, '0')}`, item]),
  )

  registros.forEach((registro) => {
    const data = new Date(registro.data)
    if (Number.isNaN(data.getTime())) return

    const chave = `${data.getFullYear()}-${String(data.getMonth() + 1).padStart(2, '0')}`
    const mes = mesesPorChave.get(chave)
    if (mes) mes.quantidade += 1
  })

  return meses
}
