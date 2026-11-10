import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  Typography,
} from '@mui/material'
import { gerarAutorizacaoOficina } from '../../api/autorizacoesOficina'
import { formatarDataHora } from '../../utils/formatadores'

function mensagemErro(falha) {
  if (!falha.response) return 'Não foi possível gerar o código de autorização.'
  if (falha.response.status === 403) return 'Você não possui permissão para autorizar uma oficina para este veículo.'
  if (falha.response.status === 404) return 'Veículo não encontrado.'
  if (falha.response.status !== 401) return 'Não foi possível gerar o código de autorização.'
  return ''
}

export default function AutorizacaoOficinaDialog({ aberto, veiculoId, aoFechar }) {
  const enviandoRef = useRef(false)
  const [autorizacao, setAutorizacao] = useState(null)
  const [gerando, setGerando] = useState(false)
  const [erro, setErro] = useState('')
  const [mensagemCopia, setMensagemCopia] = useState('')

  useEffect(() => {
    if (aberto) {
      enviandoRef.current = false
      setAutorizacao(null)
      setGerando(false)
      setErro('')
      setMensagemCopia('')
    }
  }, [aberto])

  async function gerarCodigo() {
    if (enviandoRef.current) return

    enviandoRef.current = true
    setGerando(true)
    setErro('')
    setMensagemCopia('')

    try {
      const resposta = await gerarAutorizacaoOficina(veiculoId)
      setAutorizacao(resposta)
    } catch (falha) {
      setErro(mensagemErro(falha))
    } finally {
      enviandoRef.current = false
      setGerando(false)
    }
  }

  async function copiarCodigo() {
    if (!autorizacao?.codigo || !navigator.clipboard?.writeText) {
      setMensagemCopia('Não foi possível copiar automaticamente. Selecione o código e copie manualmente.')
      return
    }

    try {
      await navigator.clipboard.writeText(autorizacao.codigo)
      setMensagemCopia('Código copiado.')
    } catch {
      setMensagemCopia('Não foi possível copiar automaticamente. Selecione o código e copie manualmente.')
    }
  }

  function fecharDialog() {
    if (gerando) return

    setAutorizacao(null)
    setErro('')
    setMensagemCopia('')
    aoFechar()
  }

  return (
    <Dialog open={aberto} onClose={fecharDialog} fullWidth maxWidth="sm">
      <DialogTitle>Autorizar oficina</DialogTitle>
      <DialogContent>
        <Stack spacing={2.5} sx={{ pt: 0.5 }}>
          <Typography color="text.secondary">
            Gere um código temporário para permitir que uma oficina registre um serviço realizado neste veículo.
          </Typography>

          {erro && <Alert severity="error">{erro}</Alert>}

          {autorizacao && (
            <Stack spacing={2}>
              <Box
                sx={{
                  p: { xs: 2.5, sm: 3 },
                  border: 1,
                  borderColor: 'primary.main',
                  borderRadius: 2,
                  bgcolor: 'rgba(11, 95, 255, 0.04)',
                  textAlign: 'center',
                }}
              >
                <Typography variant="overline" color="text.secondary">
                  Código de autorização
                </Typography>
                <Typography
                  component="p"
                  variant="h3"
                  fontWeight={900}
                  color="primary.main"
                  sx={{ letterSpacing: { xs: 3, sm: 6 }, wordBreak: 'break-all' }}
                >
                  {autorizacao.codigo}
                </Typography>
              </Box>

              <Alert severity="warning">
                Compartilhe este código somente com a empresa que está atendendo seu veículo.
              </Alert>
              <Typography variant="body2" color="text.secondary">
                Válido por 30 minutos, até {formatarDataHora(autorizacao.dataExpiracao)}.
              </Typography>
              {mensagemCopia && <Alert severity="info">{mensagemCopia}</Alert>}
            </Stack>
          )}
        </Stack>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 3, flexWrap: 'wrap' }}>
        <Button onClick={fecharDialog} color="inherit" disabled={gerando}>
          Fechar
        </Button>
        {autorizacao && (
          <Button variant="outlined" onClick={copiarCodigo} disabled={gerando}>
            Copiar código
          </Button>
        )}
        <Button variant="contained" onClick={gerarCodigo} disabled={gerando}>
          {gerando ? (
            <CircularProgress size={22} color="inherit" aria-label="Gerando código" />
          ) : autorizacao ? (
            'Gerar novo código'
          ) : (
            'Gerar código'
          )}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
