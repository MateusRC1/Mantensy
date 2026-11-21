import { useEffect, useId, useState } from 'react'
import { Alert, Box, Button, Stack, Typography } from '@mui/material'
import { validarArquivoFotoVeiculo } from '../../utils/fotoVeiculo'

export default function SeletorFotoVeiculo({ arquivo, aoSelecionar, desabilitado = false }) {
  const inputId = useId()
  const [urlPrevia, setUrlPrevia] = useState('')
  const [erro, setErro] = useState('')

  useEffect(() => {
    if (!arquivo) {
      setUrlPrevia('')
      return undefined
    }

    const url = URL.createObjectURL(arquivo)
    setUrlPrevia(url)
    return () => URL.revokeObjectURL(url)
  }, [arquivo])

  function selecionar(evento) {
    const selecionado = evento.target.files?.[0] || null
    evento.target.value = ''
    if (!selecionado) return

    const mensagem = validarArquivoFotoVeiculo(selecionado)
    if (mensagem) {
      setErro(mensagem)
      return
    }

    setErro('')
    aoSelecionar(selecionado)
  }

  function cancelarSelecao() {
    setErro('')
    aoSelecionar(null)
  }

  return (
    <Stack spacing={1.5}>
      <Box>
        <Typography fontWeight={700}>Foto do veículo</Typography>
        <Typography variant="body2" color="text.secondary">
          Opcional. Envie uma imagem JPEG ou PNG de até 5 MB.
        </Typography>
      </Box>

      {erro && <Alert severity="error">{erro}</Alert>}

      {urlPrevia && (
        <Box
          component="img"
          src={urlPrevia}
          alt="Pré-visualização da foto selecionada"
          sx={{
            width: '100%',
            height: 180,
            display: 'block',
            objectFit: 'cover',
            borderRadius: 2,
            border: 1,
            borderColor: 'divider',
          }}
        />
      )}

      {arquivo && (
        <Typography variant="body2" sx={{ overflowWrap: 'anywhere' }}>
          Arquivo: <strong>{arquivo.name}</strong>
        </Typography>
      )}

      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
        <Button component="label" htmlFor={inputId} variant="outlined" disabled={desabilitado}>
          {arquivo ? 'Escolher outra foto' : 'Selecionar foto'}
          <input
            id={inputId}
            type="file"
            accept="image/jpeg,image/png"
            hidden
            disabled={desabilitado}
            onChange={selecionar}
          />
        </Button>
        {arquivo && (
          <Button color="inherit" onClick={cancelarSelecao} disabled={desabilitado}>
            Cancelar seleção
          </Button>
        )}
      </Stack>
    </Stack>
  )
}
