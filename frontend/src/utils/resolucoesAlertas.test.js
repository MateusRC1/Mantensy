import { describe, expect, it } from 'vitest'
import {
  atualizarSelecaoAlerta,
  listarAlertasDisponiveisParaItem,
  manterSelecoesDeAlertasAtivos,
  montarResolucoesAlertas,
} from './resolucoesAlertas'

describe('resoluções de alertas', () => {
  it('impede que um alerta escolhido por outro item seja oferecido novamente', () => {
    const alertas = [{ id: 10 }, { id: 20 }, { id: 30 }]
    const selecoes = { 1: 10, 2: 20 }

    expect(listarAlertasDisponiveisParaItem(alertas, selecoes, 1)).toEqual([
      { id: 10 },
      { id: 30 },
    ])
  })

  it('adiciona e remove uma seleção sem modificar o objeto original', () => {
    const selecoes = { 1: 10 }
    const adicionadas = atualizarSelecaoAlerta(selecoes, 2, 20)
    const removidas = atualizarSelecaoAlerta(adicionadas, 1, '')

    expect(adicionadas).toEqual({ 1: 10, 2: 20 })
    expect(removidas).toEqual({ 2: 20 })
    expect(selecoes).toEqual({ 1: 10 })
  })

  it('não permite selecionar o mesmo alerta para dois itens', () => {
    const selecoes = { 1: 10 }
    expect(atualizarSelecaoAlerta(selecoes, 2, '10')).toBe(selecoes)
  })

  it('mantém somente seleções associadas a alertas ativos', () => {
    expect(manterSelecoesDeAlertasAtivos({ 1: 10, 2: 20 }, [{ id: '20' }]))
      .toEqual({ 2: 20 })
  })

  it('monta o payload numérico esperado pela API', () => {
    expect(montarResolucoesAlertas({ 4: '12', 5: '13' })).toEqual([
      { alertaId: 12, itemRegistroId: 4 },
      { alertaId: 13, itemRegistroId: 5 },
    ])
  })
})
