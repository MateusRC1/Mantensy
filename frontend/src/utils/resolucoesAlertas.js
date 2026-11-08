function mesmoId(primeiroId, segundoId) {
  return String(primeiroId) === String(segundoId)
}

export function listarAlertasDisponiveisParaItem(alertas, selecoes, itemRegistroId) {
  const alertaSelecionadoId = selecoes[itemRegistroId]
  const alertasSelecionadosPorOutrosItens = new Set(
    Object.entries(selecoes)
      .filter(([outroItemId]) => !mesmoId(outroItemId, itemRegistroId))
      .map(([, alertaId]) => String(alertaId)),
  )

  return alertas.filter(
    (alerta) =>
      mesmoId(alerta.id, alertaSelecionadoId) || !alertasSelecionadosPorOutrosItens.has(String(alerta.id)),
  )
}

export function atualizarSelecaoAlerta(selecoes, itemRegistroId, alertaId) {
  const proximas = { ...selecoes }
  if (alertaId === '') {
    delete proximas[itemRegistroId]
    return proximas
  }

  const alertaJaSelecionado = Object.entries(selecoes).some(
    ([outroItemId, alertaSelecionadoId]) =>
      !mesmoId(outroItemId, itemRegistroId) && mesmoId(alertaSelecionadoId, alertaId),
  )
  if (alertaJaSelecionado) return selecoes

  proximas[itemRegistroId] = alertaId
  return proximas
}

export function manterSelecoesDeAlertasAtivos(selecoes, alertasAtivos) {
  const idsAtivos = new Set(alertasAtivos.map((alerta) => String(alerta.id)))
  return Object.fromEntries(
    Object.entries(selecoes).filter(([, alertaId]) => idsAtivos.has(String(alertaId))),
  )
}

export function montarResolucoesAlertas(selecoes) {
  return Object.entries(selecoes).map(([itemRegistroId, alertaId]) => ({
    alertaId: Number(alertaId),
    itemRegistroId: Number(itemRegistroId),
  }))
}
