export const COMBUSTIVEIS_POR_TIPO_VEICULO = Object.freeze({
  GASOLINA: Object.freeze(['Gasolina Comum', 'Gasolina Aditivada', 'Gasolina Premium']),
  FLEX: Object.freeze(['Gasolina Comum', 'Gasolina Aditivada', 'Gasolina Premium', 'Etanol']),
  DIESEL: Object.freeze(['Diesel S500 (Comum)', 'Diesel S10']),
})

export const SUGESTOES_MANUTENCAO = Object.freeze([
  'Amortecedor dianteiro',
  'Amortecedor traseiro',
  'Bateria 5Ah',
  'Bateria 6Ah',
  'Bateria 7Ah',
  'Bateria 12Ah',
  'Bateria 40Ah',
  'Bateria 45Ah',
  'Bateria 48Ah',
  'Bateria 50Ah',
  'Bateria 60Ah',
  'Bateria 70Ah',
  'Bateria 75Ah',
  'Bateria 90Ah',
  'Bateria 95Ah',
  'Bateria 100Ah',
  'Bateria 150Ah',
  'Bateria 170Ah',
  'Bateria 180Ah',
  'Bateria 200Ah',
  'Bateria 220Ah',
  'Bateria 230Ah',
  'Correia dentada',
  'Disco de freio',
  'Filtro de ar',
  'Filtro de ar-condicionado',
  'Filtro de combustível',
  'Fluido de freio DOT 3 200ml',
  'Fluido de freio DOT 3 500ml',
  'Fluido de freio DOT 4 200ml',
  'Fluido de freio DOT 4 500ml',
  'Líquido de arrefecimento',
  'Palheta do limpador',
  'Pastilha de freio',
  'Serviço',
  'Velas de ignição',
])

export const SUGESTOES_TROCA_OLEO = Object.freeze([
  'Filtro de ar',
  'Filtro de ar-condicionado',
  'Filtro de combustível',
  'Filtro de óleo',
  'Óleo 0W-20 Sintético 1l',
  'Óleo 0W-20 Sintético 500ml',
  'Óleo 5W-30 Sintético 1l',
  'Óleo 5W-30 Sintético 500ml',
  'Óleo 5W-40 Sintético 1l',
  'Óleo 5W-40 Sintético 500ml',
  'Óleo 10W-40 Sintético 1l',
  'Óleo 10W-40 Sintético 500ml',
  'Óleo 10W-30 Semissintético 1l',
  'Óleo 10W-30 Semissintético 500ml',
  'Óleo 10W-40 Semissintético 1l',
  'Óleo 10W-40 Semissintético 500ml',
  'Óleo 15W-40 Semissintético 1l',
  'Óleo 15W-40 Semissintético 500ml',
  'Óleo 15W-40 Mineral 1l',
  'Óleo 15W-40 Mineral 500ml',
  'Óleo 20W-50 Mineral 1l',
  'Óleo 20W-50 Mineral 500ml',
  'Serviço',
])

export function obterCombustiveisPermitidos(tipoCombustivel) {
  return COMBUSTIVEIS_POR_TIPO_VEICULO[tipoCombustivel] || []
}

export function obterSugestoesPorTipoRegistro(tipoRegistro) {
  if (tipoRegistro === 'MANUTENCAO') return SUGESTOES_MANUTENCAO
  if (tipoRegistro === 'TROCA_OLEO') return SUGESTOES_TROCA_OLEO
  return []
}
