import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import ConfirmacaoRemocaoFotoDialog from './ConfirmacaoRemocaoFotoDialog'

describe('ConfirmacaoRemocaoFotoDialog', () => {
  it('confirma ou cancela a remoção pelos controles do diálogo', async () => {
    const usuario = userEvent.setup()
    const aoConfirmar = vi.fn()
    const aoFechar = vi.fn()

    render(
      <ConfirmacaoRemocaoFotoDialog
        aberto
        processando={false}
        erro=""
        aoConfirmar={aoConfirmar}
        aoFechar={aoFechar}
      />,
    )

    expect(screen.getByRole('heading', { name: 'Remover foto' })).toBeInTheDocument()
    expect(screen.getByText(/imagem padrão/i)).toBeInTheDocument()

    await usuario.click(screen.getByRole('button', { name: 'Remover foto' }))
    await usuario.click(screen.getByRole('button', { name: 'Cancelar' }))

    expect(aoConfirmar).toHaveBeenCalledOnce()
    expect(aoFechar).toHaveBeenCalledOnce()
  })

  it('bloqueia as ações enquanto a remoção está em andamento', () => {
    render(
      <ConfirmacaoRemocaoFotoDialog
        aberto
        processando
        erro=""
        aoConfirmar={vi.fn()}
        aoFechar={vi.fn()}
      />,
    )

    expect(screen.getByRole('button', { name: 'Cancelar' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Remover foto' })).toBeDisabled()
    expect(screen.getByRole('progressbar')).toBeInTheDocument()
  })

  it('apresenta a mensagem de erro recebida', () => {
    render(
      <ConfirmacaoRemocaoFotoDialog
        aberto
        processando={false}
        erro="Não foi possível remover a foto."
        aoConfirmar={vi.fn()}
        aoFechar={vi.fn()}
      />,
    )

    expect(screen.getByRole('alert')).toHaveTextContent('Não foi possível remover a foto.')
  })
})
