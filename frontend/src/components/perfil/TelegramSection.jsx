import { useEffect, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Paper,
  Stack,
  Typography,
} from '@mui/material'
import {
  consultarIntegracaoTelegram,
  desconectarTelegram,
  gerarVinculoTelegram,
} from '../../api/usuarios'

function mensagemErro(falha, padrao) {
  if (!falha.response) return 'Não foi possível conectar ao servidor.'
  if (falha.response.status === 401) return 'Sua sessão expirou. Entre novamente para continuar.'
  if (falha.response.status === 403) return 'Você não possui permissão para usar esta integração.'
  if (falha.response.status === 503) return 'A integração com Telegram está indisponível no momento.'
  return falha.response.data?.mensagem || padrao
}

function formatarData(data) {
  if (!data) return ''
  return new Intl.DateTimeFormat('pt-BR', {
    dateStyle: 'long',
    timeStyle: 'short',
  }).format(new Date(data))
}

export default function TelegramSection({ aoAtualizar }) {
  const [status, setStatus] = useState({ conectado: false })
  const [carregando, setCarregando] = useState(true)
  const [processando, setProcessando] = useState(false)
  const [aguardando, setAguardando] = useState(false)
  const [erro, setErro] = useState('')

  async function carregarStatus(exibirCarregamento = true) {
    if (exibirCarregamento) setCarregando(true)
    setErro('')
    try {
      const resposta = await consultarIntegracaoTelegram()
      setStatus(resposta)
      if (resposta.conectado) setAguardando(false)
    } catch (falha) {
      setErro(mensagemErro(falha, 'Não foi possível consultar a conexão com o Telegram.'))
    } finally {
      if (exibirCarregamento) setCarregando(false)
    }
  }

  useEffect(() => {
    carregarStatus()
  }, [])

  async function conectar() {
    const aba = window.open('about:blank', '_blank')
    if (!aba) {
      setErro('O navegador bloqueou a nova aba. Permita pop-ups e tente novamente.')
      return
    }
    aba.opener = null
    setProcessando(true)
    setErro('')
    try {
      const vinculo = await gerarVinculoTelegram()
      aba.location.href = vinculo.url
      setAguardando(true)
    } catch (falha) {
      aba.close()
      setErro(mensagemErro(falha, 'Não foi possível gerar o link de conexão.'))
    } finally {
      setProcessando(false)
    }
  }

  async function verificar() {
    setProcessando(true)
    await carregarStatus(false)
    setProcessando(false)
  }

  async function desconectar() {
    if (!window.confirm('Deseja desconectar o Telegram da sua conta Mantensy?')) return
    setProcessando(true)
    setErro('')
    try {
      await desconectarTelegram()
      setStatus({ conectado: false })
      setAguardando(false)
      aoAtualizar('Telegram desconectado do Mantensy.')
    } catch (falha) {
      setErro(mensagemErro(falha, 'Não foi possível desconectar o Telegram.'))
    } finally {
      setProcessando(false)
    }
  }

  return (
    <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 4 } }}>
      <Stack spacing={3}>
        <Box>
          <Typography component="h2" variant="h5" fontWeight={800}>
            Telegram
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Receba também pelo Telegram os alertas de manutenção próxima ou vencida.
          </Typography>
        </Box>

        {carregando ? (
          <Stack direction="row" spacing={1.5} alignItems="center">
            <CircularProgress size={24} />
            <Typography color="text.secondary">Verificando conexão...</Typography>
          </Stack>
        ) : (
          <Stack spacing={2}>
            {erro && <Alert severity="error">{erro}</Alert>}
            {status.conectado ? (
              <>
                <Alert severity="success">Telegram conectado</Alert>
                {status.dataVinculo && (
                  <Typography variant="body2" color="text.secondary">
                    Conectado em {formatarData(status.dataVinculo)}.
                  </Typography>
                )}
                <Button
                  color="error"
                  variant="outlined"
                  onClick={desconectar}
                  disabled={processando}
                  sx={{ alignSelf: { xs: 'stretch', sm: 'flex-start' } }}
                >
                  {processando ? <CircularProgress size={22} color="inherit" /> : 'Desconectar'}
                </Button>
              </>
            ) : (
              <>
                {aguardando && (
                  <Alert severity="info">
                    Finalize a conexão no Telegram pressionando Iniciar no bot.
                  </Alert>
                )}
                <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
                  <Button variant="contained" onClick={conectar} disabled={processando}>
                    {processando && !aguardando ? (
                      <CircularProgress size={22} color="inherit" />
                    ) : (
                      'Conectar Telegram'
                    )}
                  </Button>
                  {aguardando && (
                    <Button variant="outlined" onClick={verificar} disabled={processando}>
                      {processando ? <CircularProgress size={22} color="inherit" /> : 'Verificar conexão'}
                    </Button>
                  )}
                </Stack>
              </>
            )}
          </Stack>
        )}
      </Stack>
    </Paper>
  )
}
