import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('./api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    patch: vi.fn(),
    delete: vi.fn(),
  },
}))

import api from './api'
import {
  cadastrarVeiculo,
  enviarFotoVeiculo,
  listarMeusVeiculos,
  obterFotoVeiculo,
  removerFotoVeiculo,
} from './veiculos'

describe('API de veículos', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('lista os veículos do proprietário', async () => {
    const veiculos = [{ id: 1, placa: 'ABC1D23' }]
    api.get.mockResolvedValue({ data: veiculos })

    await expect(listarMeusVeiculos()).resolves.toEqual(veiculos)
    expect(api.get).toHaveBeenCalledWith('/api/veiculos/meus')
  })

  it('cadastra um veículo enviando o payload informado', async () => {
    const dados = { placa: 'ABC1D23', marca: 'Volkswagen', modelo: 'Polo' }
    const resposta = { id: 7, ...dados }
    api.post.mockResolvedValue({ data: resposta })

    await expect(cadastrarVeiculo(dados)).resolves.toEqual(resposta)
    expect(api.post).toHaveBeenCalledWith('/api/veiculos', dados)
  })

  it('envia a foto em FormData com o campo exigido pelo backend', async () => {
    const arquivo = new File(['imagem'], 'veiculo.png', { type: 'image/png' })
    api.put.mockResolvedValue({})

    await enviarFotoVeiculo(7, arquivo)

    expect(api.put).toHaveBeenCalledOnce()
    const [url, formulario, configuracao] = api.put.mock.calls[0]
    expect(url).toBe('/api/veiculos/7/foto')
    expect(formulario).toBeInstanceOf(FormData)
    expect(formulario.get('foto')).toBe(arquivo)
    expect(configuracao).toEqual({ headers: { 'Content-Type': undefined } })
  })

  it('consulta a foto como blob e encaminha o sinal de cancelamento', async () => {
    const controle = new AbortController()
    const blob = new Blob(['imagem'], { type: 'image/jpeg' })
    api.get.mockResolvedValue({ data: blob })

    await expect(obterFotoVeiculo(7, controle.signal)).resolves.toBe(blob)
    expect(api.get).toHaveBeenCalledWith('/api/veiculos/7/foto', {
      responseType: 'blob',
      signal: controle.signal,
    })
  })

  it('remove a foto pelo endpoint protegido do veículo', async () => {
    api.delete.mockResolvedValue({})

    await removerFotoVeiculo(7)

    expect(api.delete).toHaveBeenCalledWith('/api/veiculos/7/foto')
  })
})
