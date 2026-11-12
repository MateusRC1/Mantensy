import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  IconButton,
  InputAdornment,
  Stack,
  SvgIcon,
  TextField,
  Typography,
  useMediaQuery,
  useTheme,
} from '@mui/material'
import { encerrarPropriedade } from '../../api/veiculos'

function IconeVisibilidade({ visivel }) {
  return (
    <SvgIcon fontSize="small">
      {visivel ? (
        <path d="M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5C21.27 7.61 17 4.5 12 4.5Zm0 12.5a5 5 0 1 1 0-10 5 5 0 0 1 0 10Zm0-8a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z" />
      ) : (
        <path d="m2.1 3.51 2.36 2.36A11.8 11.8 0 0 0 1 12c1.73 4.39 6 7.5 11 7.5 1.84 0 3.57-.42 5.08-1.16l3.31 3.31 1.27-1.27L3.37 2.24 2.1 3.51ZM12 17a5 5 0 0 1-5-5c0-.68.14-1.33.39-1.92l1.53 1.53A3 3 0 0 0 12.39 15l1.53 1.53c-.59.3-1.24.47-1.92.47Zm10.9-5a11.8 11.8 0 0 0-8.44-7.13l-2.1 2.1A5 5 0 0 1 17 11.61l3.22 3.22A11.8 11.8 0 0 0 22.9 12Z" />
      )}
    </SvgIcon>
  )
}

function obterMensagemErro(falha) {
  if (!falha.response) return 'Não foi possível conectar ao servidor.'

  const { status, data } = falha.response
  const mensagem = data?.mensagem

  if (status === 400) return mensagem || 'Informe sua senha atual.'
  if (status === 401) return 'Senha atual inválida.'
  if (status === 403) return 'Você não possui permissão para encerrar esta propriedade.'
  if (status === 404) return mensagem || 'Veículo ou propriedade atual não encontrada.'
  if (status === 409) return mensagem || 'Existe uma pendência que impede o encerramento da propriedade.'
  return 'Não foi possível encerrar a propriedade. Tente novamente.'
}

export default function EncerrarPropriedadeDialog({ aberto, veiculo, aoFechar, aoEncerrar }) {
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))
  const [senhaAtual, setSenhaAtual] = useState('')
  const [senhaVisivel, setSenhaVisivel] = useState(false)
  const [erroSenha, setErroSenha] = useState('')
  const [erroEnvio, setErroEnvio] = useState('')
  const [enviando, setEnviando] = useState(false)
  const enviandoRef = useRef(false)

  useEffect(() => {
    if (!aberto) return
    setSenhaAtual('')
    setSenhaVisivel(false)
    setErroSenha('')
    setErroEnvio('')
    setEnviando(false)
    enviandoRef.current = false
  }, [aberto])

  async function enviar(evento) {
    evento.preventDefault()
    if (enviandoRef.current) return

    enviandoRef.current = true
    setEnviando(true)
    setErroSenha('')
    setErroEnvio('')

    if (!senhaAtual) {
      setErroSenha('A senha atual é obrigatória.')
      enviandoRef.current = false
      setEnviando(false)
      return
    }

    try {
      await encerrarPropriedade(veiculo.id, senhaAtual)
      setSenhaAtual('')
      await aoEncerrar()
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
      <DialogTitle fontWeight={800}>Encerrar propriedade do veículo?</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.5}>
          <Stack spacing={0.25}>
            <Typography variant="h6" fontWeight={800}>
              {veiculo?.marca} {veiculo?.modelo}
            </Typography>
            <Typography color="text.secondary">{veiculo?.placa}</Typography>
          </Stack>

          <Alert severity="warning">
            Esta operação não poderá ser desfeita.
          </Alert>

          <Stack component="ul" spacing={1} sx={{ pl: 3, my: 0, color: 'text.secondary' }}>
            <Typography component="li">O veículo deixará de aparecer na sua conta.</Typography>
            <Typography component="li">Todo o histórico do veículo será preservado.</Typography>
            <Typography component="li">O veículo ficará sem proprietário atual.</Typography>
          </Stack>

          {erroEnvio && <Alert severity="error">{erroEnvio}</Alert>}

          <TextField
            label="Senha atual"
            type={senhaVisivel ? 'text' : 'password'}
            value={senhaAtual}
            onChange={(evento) => {
              setSenhaAtual(evento.target.value)
              setErroSenha('')
              setErroEnvio('')
            }}
            error={Boolean(erroSenha)}
            helperText={erroSenha || 'Confirme sua senha para continuar.'}
            autoComplete="current-password"
            required
            autoFocus
            fullWidth
            disabled={enviando}
            slotProps={{
              input: {
                endAdornment: (
                  <InputAdornment position="end">
                    <IconButton
                      edge="end"
                      onClick={() => setSenhaVisivel((visivel) => !visivel)}
                      onMouseDown={(evento) => evento.preventDefault()}
                      aria-label={senhaVisivel ? 'Ocultar senha' : 'Mostrar senha'}
                      disabled={enviando}
                    >
                      <IconeVisibilidade visivel={senhaVisivel} />
                    </IconButton>
                  </InputAdornment>
                ),
              },
            }}
          />
        </Stack>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={solicitarFechamento} color="inherit" disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" variant="contained" color="error" disabled={enviando}>
          {enviando ? (
            <CircularProgress size={22} color="inherit" aria-label="Encerrando propriedade" />
          ) : (
            'Encerrar propriedade'
          )}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
