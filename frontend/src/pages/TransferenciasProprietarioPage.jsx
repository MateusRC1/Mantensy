import { useCallback, useEffect, useState } from 'react'
import { Alert, Box, Button, Container, Paper, Skeleton, Snackbar, Stack, Typography } from '@mui/material'
import {
  aceitarTransferencia,
  listarTransferenciasRecebidas,
  recusarTransferencia,
} from '../api/transferencias'
import ConfirmacaoTransferenciaDialog from '../components/transferencias/ConfirmacaoTransferenciaDialog'
import TransferenciaRecebidaCard from '../components/transferencias/TransferenciaRecebidaCard'

function ListaCarregando() {
  return (
    <Box
      aria-label="Carregando transferências"
      sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 3 }}
    >
      {[1, 2].map((item) => (
        <Paper key={item} variant="outlined" sx={{ p: 3 }}>
          <Stack spacing={1.5}>
            <Skeleton variant="text" width="55%" height={34} />
            <Skeleton variant="rounded" width={160} height={26} />
            <Skeleton variant="text" width="45%" />
            <Skeleton variant="text" width="70%" />
            <Skeleton variant="rounded" height={42} sx={{ mt: 1 }} />
          </Stack>
        </Paper>
      ))}
    </Box>
  )
}

function obterMensagemErroListagem(falha) {
  if (!falha.response) return 'Não foi possível conectar ao servidor para carregar as transferências.'
  if (falha.response.status === 403) return 'Você não possui permissão para visualizar transferências.'
  return falha.response.status === 401 ? '' : 'Não foi possível carregar as transferências.'
}

export default function TransferenciasProprietarioPage() {
  const [transferencias, setTransferencias] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')
  const [confirmacao, setConfirmacao] = useState(null)
  const [mensagemSucesso, setMensagemSucesso] = useState('')

  const carregarTransferencias = useCallback(async () => {
    setCarregando(true)
    setErro('')

    try {
      const resposta = await listarTransferenciasRecebidas()
      setTransferencias(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setErro(obterMensagemErroListagem(falha))
    } finally {
      setCarregando(false)
    }
  }, [])

  useEffect(() => {
    carregarTransferencias()
  }, [carregarTransferencias])

  function abrirConfirmacao(transferencia, acao) {
    setConfirmacao({ transferencia, acao })
  }

  async function processarConfirmacao() {
    if (confirmacao.acao === 'aceitar') {
      return aceitarTransferencia(confirmacao.transferencia.id)
    }
    return recusarTransferencia(confirmacao.transferencia.id)
  }

  async function concluirResposta() {
    const acao = confirmacao.acao
    await carregarTransferencias()
    setConfirmacao(null)
    setMensagemSucesso(
      acao === 'aceitar' ? 'Transferência aceita com sucesso.' : 'Transferência recusada.',
    )
  }

  const aceitando = confirmacao?.acao === 'aceitar'

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={4}>
        <Box>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Transferências
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Analise os veículos que outros proprietários enviaram para você.
          </Typography>
        </Box>

        {carregando && <ListaCarregando />}

        {!carregando && erro && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={carregarTransferencias}>
                Tentar novamente
              </Button>
            }
          >
            {erro}
          </Alert>
        )}

        {!carregando && !erro && transferencias.length === 0 && (
          <Paper variant="outlined" sx={{ py: { xs: 5, sm: 7 }, px: 3, textAlign: 'center' }}>
            <Typography variant="h6" fontWeight={800}>
              Você não possui transferências aguardando sua resposta.
            </Typography>
          </Paper>
        )}

        {!carregando && !erro && transferencias.length > 0 && (
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
              gap: 3,
            }}
          >
            {transferencias.map((transferencia) => (
              <TransferenciaRecebidaCard
                key={transferencia.id}
                transferencia={transferencia}
                aoAceitar={(item) => abrirConfirmacao(item, 'aceitar')}
                aoRecusar={(item) => abrirConfirmacao(item, 'recusar')}
              />
            ))}
          </Box>
        )}
      </Stack>

      <ConfirmacaoTransferenciaDialog
        aberto={Boolean(confirmacao)}
        titulo={aceitando ? 'Aceitar transferência' : 'Recusar transferência'}
        descricao={
          aceitando
            ? 'Ao aceitar, você passará a ser o proprietário deste veículo no Mantensy e terá acesso ao seu histórico.'
            : 'Ao recusar, o veículo permanecerá com o proprietário atual.'
        }
        textoConfirmar={aceitando ? 'Aceitar transferência' : 'Recusar transferência'}
        corConfirmar={aceitando ? 'primary' : 'error'}
        aoConfirmar={processarConfirmacao}
        aoFechar={() => setConfirmacao(null)}
        aoConcluir={concluirResposta}
      />

      <Snackbar
        open={Boolean(mensagemSucesso)}
        autoHideDuration={5000}
        onClose={() => setMensagemSucesso('')}
        message={mensagemSucesso}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
      />
    </Container>
  )
}
