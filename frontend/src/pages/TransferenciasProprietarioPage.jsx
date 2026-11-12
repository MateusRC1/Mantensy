import { useCallback, useEffect, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Container,
  Paper,
  Skeleton,
  Snackbar,
  Stack,
  Tab,
  Tabs,
  Typography,
} from '@mui/material'
import {
  aceitarTransferencia,
  cancelarTransferencia,
  listarTransferenciasEnviadas,
  listarTransferenciasRecebidas,
  recusarTransferencia,
} from '../api/transferencias'
import ConfirmacaoTransferenciaDialog from '../components/transferencias/ConfirmacaoTransferenciaDialog'
import TransferenciaEnviadaCard from '../components/transferencias/TransferenciaEnviadaCard'
import TransferenciaRecebidaCard from '../components/transferencias/TransferenciaRecebidaCard'

function ListaCarregando({ tipo }) {
  return (
    <Box
      aria-label={`Carregando transferências ${tipo}`}
      sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 3 }}
    >
      {[1, 2].map((item) => (
        <Paper key={item} variant="outlined" sx={{ p: 3 }}>
          <Stack spacing={1.5}>
            <Skeleton variant="text" width="55%" height={34} />
            <Skeleton variant="text" width="30%" />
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

function EstadoListagem({ carregando, erro, itens, tipo, aoTentarNovamente, renderizarItem }) {
  if (carregando) return <ListaCarregando tipo={tipo} />

  if (erro) {
    return (
      <Alert
        severity="error"
        action={
          <Button color="inherit" size="small" onClick={aoTentarNovamente}>
            Tentar novamente
          </Button>
        }
      >
        {erro}
      </Alert>
    )
  }

  if (itens.length === 0) {
    return (
      <Paper variant="outlined" sx={{ py: { xs: 5, sm: 7 }, px: 3, textAlign: 'center' }}>
        <Typography variant="h6" fontWeight={800}>
          {tipo === 'recebidas'
            ? 'Você não possui transferências aguardando sua resposta.'
            : 'Você ainda não realizou solicitações de transferência.'}
        </Typography>
      </Paper>
    )
  }

  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
        gap: 3,
      }}
    >
      {itens.map(renderizarItem)}
    </Box>
  )
}

export default function TransferenciasProprietarioPage() {
  const [abaAtiva, setAbaAtiva] = useState(0)
  const [recebidas, setRecebidas] = useState([])
  const [carregandoRecebidas, setCarregandoRecebidas] = useState(true)
  const [erroRecebidas, setErroRecebidas] = useState('')
  const [enviadas, setEnviadas] = useState([])
  const [carregandoEnviadas, setCarregandoEnviadas] = useState(true)
  const [erroEnviadas, setErroEnviadas] = useState('')
  const [confirmacao, setConfirmacao] = useState(null)
  const [mensagemSucesso, setMensagemSucesso] = useState('')
  const enviadasSolicitadasRef = useRef(false)

  const carregarRecebidas = useCallback(async () => {
    setCarregandoRecebidas(true)
    setErroRecebidas('')

    try {
      const resposta = await listarTransferenciasRecebidas()
      setRecebidas(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setErroRecebidas(obterMensagemErroListagem(falha))
    } finally {
      setCarregandoRecebidas(false)
    }
  }, [])

  const carregarEnviadas = useCallback(async () => {
    setCarregandoEnviadas(true)
    setErroEnviadas('')

    try {
      const resposta = await listarTransferenciasEnviadas()
      setEnviadas(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setErroEnviadas(obterMensagemErroListagem(falha))
    } finally {
      setCarregandoEnviadas(false)
    }
  }, [])

  useEffect(() => {
    carregarRecebidas()
  }, [carregarRecebidas])

  useEffect(() => {
    if (abaAtiva !== 1 || enviadasSolicitadasRef.current) return
    enviadasSolicitadasRef.current = true
    carregarEnviadas()
  }, [abaAtiva, carregarEnviadas])

  function abrirConfirmacao(transferencia, acao) {
    setConfirmacao({ transferencia, acao })
  }

  async function processarConfirmacao() {
    if (confirmacao.acao === 'aceitar') {
      return aceitarTransferencia(confirmacao.transferencia.id)
    }
    if (confirmacao.acao === 'recusar') {
      return recusarTransferencia(confirmacao.transferencia.id)
    }
    return cancelarTransferencia(confirmacao.transferencia.id)
  }

  async function concluirResposta() {
    const acao = confirmacao.acao

    if (acao === 'cancelar') {
      await carregarEnviadas()
    } else {
      await carregarRecebidas()
    }

    setConfirmacao(null)
    setMensagemSucesso({
      aceitar: 'Transferência aceita com sucesso.',
      recusar: 'Transferência recusada.',
      cancelar: 'Transferência cancelada.',
    }[acao])
  }

  const aceitando = confirmacao?.acao === 'aceitar'
  const recusando = confirmacao?.acao === 'recusar'

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Transferências
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Acompanhe as transferências recebidas e enviadas.
          </Typography>
        </Box>

        <Paper variant="outlined" sx={{ overflow: 'hidden' }}>
          <Tabs
            value={abaAtiva}
            onChange={(_, valor) => setAbaAtiva(valor)}
            variant="fullWidth"
            aria-label="Tipos de transferência"
          >
            <Tab id="aba-transferencias-recebidas" aria-controls="painel-transferencias-recebidas" label="Recebidas" />
            <Tab id="aba-transferencias-enviadas" aria-controls="painel-transferencias-enviadas" label="Enviadas" />
          </Tabs>
        </Paper>

        <Box
          role="tabpanel"
          id="painel-transferencias-recebidas"
          aria-labelledby="aba-transferencias-recebidas"
          hidden={abaAtiva !== 0}
        >
          {abaAtiva === 0 && (
            <EstadoListagem
              carregando={carregandoRecebidas}
              erro={erroRecebidas}
              itens={recebidas}
              tipo="recebidas"
              aoTentarNovamente={carregarRecebidas}
              renderizarItem={(transferencia) => (
                <TransferenciaRecebidaCard
                  key={transferencia.id}
                  transferencia={transferencia}
                  aoAceitar={(item) => abrirConfirmacao(item, 'aceitar')}
                  aoRecusar={(item) => abrirConfirmacao(item, 'recusar')}
                />
              )}
            />
          )}
        </Box>

        <Box
          role="tabpanel"
          id="painel-transferencias-enviadas"
          aria-labelledby="aba-transferencias-enviadas"
          hidden={abaAtiva !== 1}
        >
          {abaAtiva === 1 && (
            <EstadoListagem
              carregando={carregandoEnviadas}
              erro={erroEnviadas}
              itens={enviadas}
              tipo="enviadas"
              aoTentarNovamente={carregarEnviadas}
              renderizarItem={(transferencia) => (
                <TransferenciaEnviadaCard
                  key={transferencia.id}
                  transferencia={transferencia}
                  aoCancelar={(item) => abrirConfirmacao(item, 'cancelar')}
                />
              )}
            />
          )}
        </Box>
      </Stack>

      <ConfirmacaoTransferenciaDialog
        aberto={Boolean(confirmacao)}
        titulo={aceitando ? 'Aceitar transferência' : recusando ? 'Recusar transferência' : 'Cancelar transferência'}
        descricao={
          aceitando
            ? 'Ao aceitar, você passará a ser o proprietário deste veículo no Mantensy e terá acesso ao seu histórico.'
            : recusando
              ? 'Ao recusar, o veículo permanecerá com o proprietário atual.'
              : 'Ao cancelar, o veículo continuará vinculado à sua conta e o destinatário não poderá mais aceitar esta solicitação.'
        }
        textoConfirmar={aceitando ? 'Aceitar transferência' : recusando ? 'Recusar transferência' : 'Cancelar transferência'}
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
