const formatadorNumero = new Intl.NumberFormat('pt-BR')

export function formatarQuilometragem(valor) {
  const quilometragem = Number(valor)

  if (!Number.isFinite(quilometragem)) {
    return 'Quilometragem não informada'
  }

  return `${formatadorNumero.format(quilometragem)} km`
}
