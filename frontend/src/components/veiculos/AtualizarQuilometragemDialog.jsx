import { useEffect, useState } from 'react'
import {
  Alert,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  TextField,
  Typography,
  useMediaQuery,
} from '@mui/material'
import { useTheme } from '@mui/material/styles'
import { atualizarQuilometragem } from '../../api/veiculos'
import { formatarQuilometragem } from '../../utils/formatadores'

function validar(valor, quilometragemAtual) {
  if (valor === '') {
    return 'A nova quilometragem é obrigatória.'
  }

  const novaQuilometragem = Number(valor)

  if (!Number.isInteger(novaQuilometragem) || novaQuilometragem < 0) {
    return 'Informe um número inteiro igual ou maior que zero.'
  }

  if (novaQuilometragem < quilometragemAtual) {
    return 'A nova quilometragem não pode ser menor que a atual.'
  }

  return ''
}

export default function AtualizarQuilometragemDialog({
  aberto,
  veiculoId,
  quilometragemAtual,
  aoFechar,
  aoAtualizar,
}) {
  const [novaQuilometragem, setNovaQuilometragem] = useState('')
  const [erroCampo, setErroCampo] = useState('')
  const [erroGeral, setErroGeral] = useState('')
  const [enviando, setEnviando] = useState(false)
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))

  useEffect(() => {
    if (aberto) {
      setNovaQuilometragem(String(quilometragemAtual))
      setErroCampo('')
      setErroGeral('')
    }
  }, [aberto, quilometragemAtual])

  function alterarValor(valor) {
    setNovaQuilometragem(valor)
    setErroCampo('')
    setErroGeral('')
  }

  function solicitarFechamento() {
    if (!enviando) aoFechar()
  }

  async function enviarFormulario(evento) {
    evento.preventDefault()
    const erroValidacao = validar(novaQuilometragem, quilometragemAtual)

    if (erroValidacao) {
      setErroCampo(erroValidacao)
      return
    }

    const valor = Number(novaQuilometragem)
    setEnviando(true)
    setErroGeral('')

    try {
      await atualizarQuilometragem(veiculoId, valor)
      aoAtualizar(valor)
    } catch (erro) {
      const status = erro.response?.status
      const resposta = erro.response?.data

      if (!erro.response) {
        setErroGeral('Não foi possível conectar ao servidor.')
      } else if (status === 400) {
        setErroCampo(
          resposta?.campos?.quilometragem ||
            resposta?.mensagem ||
            'Não foi possível atualizar para a quilometragem informada.',
        )
      } else if (status === 403) {
        setErroGeral('Você não possui permissão para atualizar este veículo.')
      } else if (status === 404) {
        setErroGeral('Veículo não encontrado.')
      } else if (status !== 401) {
        setErroGeral('Não foi possível atualizar a quilometragem. Tente novamente.')
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Dialog
      open={aberto}
      onClose={solicitarFechamento}
      fullWidth
      maxWidth="xs"
      fullScreen={telaPequena}
      slotProps={{ paper: { component: 'form', onSubmit: enviarFormulario, noValidate: true } }}
    >
      <DialogTitle fontWeight={800}>Atualizar quilometragem</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.5} sx={{ pt: 1 }}>
          {erroGeral && <Alert severity="error">{erroGeral}</Alert>}

          <Typography color="text.secondary">
            Quilometragem atual: <strong>{formatarQuilometragem(quilometragemAtual)}</strong>
          </Typography>

          <TextField
            label="Nova quilometragem"
            type="number"
            value={novaQuilometragem}
            onChange={(evento) => alterarValor(evento.target.value)}
            error={Boolean(erroCampo)}
            helperText={erroCampo}
            slotProps={{ htmlInput: { min: quilometragemAtual, step: 1 } }}
            autoFocus
            required
            disabled={enviando}
          />
        </Stack>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={solicitarFechamento} color="inherit" disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" variant="contained" disabled={enviando}>
          {enviando ? <CircularProgress size={22} color="inherit" aria-label="Atualizando" /> : 'Atualizar'}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
