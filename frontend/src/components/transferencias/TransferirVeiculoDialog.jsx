import { useEffect, useRef, useState } from 'react'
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
  useTheme,
} from '@mui/material'
import { solicitarTransferencia } from '../../api/transferencias'

const ESTADO_INICIAL = {
  emailDestinatario: '',
  senhaSolicitante: '',
}

function obterMensagemErro(falha) {
  if (!falha.response) return 'Não foi possível conectar ao servidor.'

  const { status, data } = falha.response
  const mensagem = data?.mensagem || ''
  const primeiroErro = data?.campos && Object.values(data.campos)[0]

  if (status === 400) {
    if (mensagem.toLowerCase().includes('senha')) return 'Senha atual inválida.'
    if (mensagem.includes('PROPRIETARIO') || mensagem.toLowerCase().includes('disponível')) {
      return 'O destinatário precisa possuir uma conta ativa de proprietário.'
    }
    if (mensagem.toLowerCase().includes('diferente do solicitante')) {
      return 'Informe o e-mail de outro proprietário.'
    }
    return primeiroErro || mensagem || 'Verifique os dados informados.'
  }

  if (status === 403) return 'Você não possui permissão para transferir este veículo.'
  if (status === 404) return 'Não foi encontrado um proprietário com o e-mail informado.'
  if (status === 409) return 'Já existe uma transferência pendente para este veículo.'

  return 'Não foi possível solicitar a transferência. Tente novamente.'
}

export default function TransferirVeiculoDialog({ aberto, veiculo, aoFechar, aoSolicitar }) {
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))
  const [dados, setDados] = useState(ESTADO_INICIAL)
  const [erros, setErros] = useState({})
  const [erroEnvio, setErroEnvio] = useState('')
  const [enviando, setEnviando] = useState(false)
  const enviandoRef = useRef(false)

  useEffect(() => {
    if (!aberto) return
    setDados(ESTADO_INICIAL)
    setErros({})
    setErroEnvio('')
    setEnviando(false)
    enviandoRef.current = false
  }, [aberto])

  function alterarCampo(campo, valor) {
    setDados((atuais) => ({ ...atuais, [campo]: valor }))
    setErros((atuais) => ({ ...atuais, [campo]: undefined }))
    setErroEnvio('')
  }

  function validar() {
    const novosErros = {}
    const email = dados.emailDestinatario.trim()

    if (!email) {
      novosErros.emailDestinatario = 'O e-mail do destinatário é obrigatório.'
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      novosErros.emailDestinatario = 'Informe um e-mail válido.'
    }

    if (!dados.senhaSolicitante) {
      novosErros.senhaSolicitante = 'A senha atual é obrigatória.'
    }

    setErros(novosErros)
    return Object.keys(novosErros).length === 0
  }

  async function enviar(evento) {
    evento.preventDefault()
    if (enviandoRef.current) return

    enviandoRef.current = true
    setEnviando(true)
    setErroEnvio('')

    if (!validar()) {
      enviandoRef.current = false
      setEnviando(false)
      return
    }

    try {
      const transferencia = await solicitarTransferencia({
        veiculoId: veiculo.id,
        emailDestinatario: dados.emailDestinatario.trim(),
        senhaSolicitante: dados.senhaSolicitante,
      })
      await aoSolicitar(transferencia)
    } catch (falha) {
      enviandoRef.current = false
      setEnviando(false)
      setErroEnvio(obterMensagemErro(falha))
    }
  }

  function solicitarFechamento() {
    if (!enviandoRef.current) aoFechar()
  }

  return (
    <Dialog
      open={aberto}
      onClose={solicitarFechamento}
      fullWidth
      maxWidth="sm"
      fullScreen={telaPequena}
      slotProps={{ paper: { component: 'form', onSubmit: enviar, noValidate: true } }}
    >
      <DialogTitle fontWeight={800}>Transferir veículo</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.5} sx={{ pt: 0.5 }}>
          <Typography color="text.secondary">
            Envie {veiculo?.marca} {veiculo?.modelo} ({veiculo?.placa}) para outro proprietário do Mantensy.
          </Typography>

          <Alert severity="warning">
            A propriedade só será alterada depois que o destinatário aceitar a transferência.
          </Alert>

          {erroEnvio && <Alert severity="error">{erroEnvio}</Alert>}

          <TextField
            label="E-mail do destinatário"
            type="email"
            value={dados.emailDestinatario}
            onChange={(evento) => alterarCampo('emailDestinatario', evento.target.value)}
            error={Boolean(erros.emailDestinatario)}
            helperText={erros.emailDestinatario}
            autoComplete="email"
            required
            autoFocus
            fullWidth
            disabled={enviando}
          />
          <TextField
            label="Senha atual"
            type="password"
            value={dados.senhaSolicitante}
            onChange={(evento) => alterarCampo('senhaSolicitante', evento.target.value)}
            error={Boolean(erros.senhaSolicitante)}
            helperText={erros.senhaSolicitante || 'Confirme sua senha para solicitar a transferência.'}
            autoComplete="current-password"
            required
            fullWidth
            disabled={enviando}
          />
        </Stack>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={solicitarFechamento} color="inherit" disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" variant="contained" disabled={enviando}>
          {enviando ? (
            <CircularProgress size={22} color="inherit" aria-label="Solicitando transferência" />
          ) : (
            'Solicitar transferência'
          )}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
