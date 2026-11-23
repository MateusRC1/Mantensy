import { describe, expect, it } from 'vitest'
import {
  apresentarEmpresaRegistro,
  apresentarMotivoAlerta,
  apresentarStatusTransferencia,
  apresentarTipoCombustivel,
  cnpjValido,
  formatarCnpj,
  formatarData,
  formatarMesAno,
  formatarMoeda,
  formatarQuilometragem,
  normalizarCnpj,
} from './formatadores'

describe('formatadores', () => {
  it('formata quilometragem válida e rejeita valores inválidos', () => {
    expect(formatarQuilometragem(72500)).toBe('72.500 km')
    expect(formatarQuilometragem('invalida')).toBe('Quilometragem não informada')
    expect(formatarQuilometragem(null)).toBe('Quilometragem não informada')
  })

  it('normaliza, formata e valida CNPJ', () => {
    expect(normalizarCnpj('11.222.333/0001-81')).toBe('11222333000181')
    expect(formatarCnpj('11222333000181')).toBe('11.222.333/0001-81')
    expect(cnpjValido('11.222.333/0001-81')).toBe(true)
    expect(cnpjValido('11.111.111/1111-11')).toBe(false)
  })

  it('formata valores monetários no padrão brasileiro', () => {
    expect(formatarMoeda(1234.5)).toMatch(/R\$.*1\.234,50/)
    expect(formatarMoeda('invalido')).toBe('Valor não informado')
  })

  it('formata datas sem deslocamento de fuso para data civil', () => {
    expect(formatarData('2026-11-23')).toBe('23/11/2026')
    expect(formatarData('invalida')).toBe('Data não informada')
  })

  it('formata mês e ano e rejeita períodos inválidos', () => {
    expect(formatarMesAno(2026, 11)).toMatch(/nov\.?.*26/i)
    expect(formatarMesAno(2026, 13)).toBe('Período inválido')
  })

  it('apresenta rótulos de domínio e fallbacks seguros', () => {
    expect(apresentarStatusTransferencia('PENDENTE')).toBe('Aguardando resposta')
    expect(apresentarMotivoAlerta('AMBOS')).toBe('Quilometragem e tempo')
    expect(apresentarTipoCombustivel('FLEX')).toBe('Flex')
    expect(apresentarTipoCombustivel('DESCONHECIDO')).toBe('Não informado')
  })

  it('apresenta a empresa apenas para registros empresariais', () => {
    expect(apresentarEmpresaRegistro({ origem: 'EMPRESA', nomeFantasiaEmpresa: ' Oficina Sul ' }))
      .toBe('Oficina Sul')
    expect(apresentarEmpresaRegistro({ origem: 'EMPRESA', nomeFantasiaEmpresa: ' ' }))
      .toBe('Registrado por uma empresa')
    expect(apresentarEmpresaRegistro({ origem: 'PROPRIETARIO' })).toBe('')
  })
})
