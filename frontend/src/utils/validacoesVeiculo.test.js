import { describe, expect, it } from 'vitest'
import {
  ANO_MINIMO_VEICULO,
  normalizarPlacaVisual,
  obterAnoMaximoVeiculo,
  placaVeiculoValida,
  TAMANHO_MAXIMO_TEXTO_VEICULO,
  validarDadosCadastraisVeiculo,
} from './validacoesVeiculo'

const dadosValidos = {
  marca: 'Volkswagen',
  modelo: 'Polo',
  placa: 'ABC1D23',
  ano: '2024',
  tipoCombustivel: 'FLEX',
}

describe('validações de veículo', () => {
  it('aceita placas brasileiras antigas e Mercosul', () => {
    expect(placaVeiculoValida('ABC-1234')).toBe(true)
    expect(placaVeiculoValida('ABC1D23')).toBe(true)
    expect(placaVeiculoValida('ABC-1D23')).toBe(true)
  })

  it('rejeita placa em formato inválido', () => {
    expect(placaVeiculoValida('AB-123')).toBe(false)
  })

  it('normaliza a apresentação da placa para letras maiúsculas', () => {
    expect(normalizarPlacaVisual('abc1d23')).toBe('ABC1D23')
  })

  it('não retorna erros para dados cadastrais válidos', () => {
    expect(validarDadosCadastraisVeiculo(dadosValidos)).toEqual({})
  })

  it('valida os campos obrigatórios', () => {
    expect(validarDadosCadastraisVeiculo({
      marca: ' ',
      modelo: '',
      placa: '',
      ano: '',
      tipoCombustivel: '',
    })).toEqual({
      marca: 'A marca é obrigatória.',
      modelo: 'O modelo é obrigatório.',
      placa: 'A placa é obrigatória.',
      tipoCombustivel: 'Selecione o tipo de combustível.',
    })
  })

  it('valida limites de texto e intervalo do ano', () => {
    const textoLongo = 'a'.repeat(TAMANHO_MAXIMO_TEXTO_VEICULO + 1)
    const erros = validarDadosCadastraisVeiculo({
      ...dadosValidos,
      marca: textoLongo,
      modelo: textoLongo,
      ano: String(obterAnoMaximoVeiculo() + 1),
    })

    expect(erros.marca).toContain(String(TAMANHO_MAXIMO_TEXTO_VEICULO))
    expect(erros.modelo).toContain(String(TAMANHO_MAXIMO_TEXTO_VEICULO))
    expect(erros.ano).toBe(
      `Informe um ano entre ${ANO_MINIMO_VEICULO} e ${obterAnoMaximoVeiculo()}.`,
    )
  })
})
