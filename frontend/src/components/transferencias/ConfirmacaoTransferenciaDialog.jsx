import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Typography,
} from '@mui/material'

function obterMensagemErro(falha) {
  if (!falha.response) return 'Não foi possível conectar ao servidor.'

  const { status, data } = falha.response
  if (status === 400) return data?.mensagem || 'Esta operação não pode ser realizada.'
  if (status === 403) return 'Você não possui permissão para responder esta transferência.'
  if (status === 404) return 'Transferência não encontrada.'
  if (status === 409) return 'Esta transferência já foi processada ou não está mais pendente.'
  return 'Não foi possível processar a transferência. Tente novamente.'
}

export default function ConfirmacaoTransferenciaDialog({
  aberto,
  titulo,
  descricao,
  textoConfirmar,
  corConfirmar = 'primary',
  aoConfirmar,
  aoFechar,
  aoConcluir,
}) {
  const [processando, setProcessando] = useState(false)
  const [erro, setErro] = useState('')
  const processandoRef = useRef(false)

  useEffect(() => {
    if (!aberto) return
    setProcessando(false)
    setErro('')
    processandoRef.current = false
  }, [aberto])

  async function confirmar() {
    if (processandoRef.current) return

    processandoRef.current = true
    setProcessando(true)
    setErro('')

    try {
      const transferencia = await aoConfirmar()
      await aoConcluir(transferencia)
    } catch (falha) {
      processandoRef.current = false
      setProcessando(false)
      setErro(obterMensagemErro(falha))
    }
  }

  function solicitarFechamento() {
    if (!processandoRef.current) aoFechar()
  }

  return (
    <Dialog open={aberto} onClose={solicitarFechamento} fullWidth maxWidth="sm">
      <DialogTitle fontWeight={800}>{titulo}</DialogTitle>
      <DialogContent dividers>
        {erro && <Alert severity="error" sx={{ mb: 2 }}>{erro}</Alert>}
        <Typography>{descricao}</Typography>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={solicitarFechamento} color="inherit" disabled={processando}>
          Cancelar
        </Button>
        <Button variant="contained" color={corConfirmar} onClick={confirmar} disabled={processando}>
          {processando && <CircularProgress size={18} color="inherit" sx={{ mr: 1 }} />}
          {textoConfirmar}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
