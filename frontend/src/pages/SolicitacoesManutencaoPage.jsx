import { useCallback, useEffect, useState } from 'react'
import { Alert, Box, Button, Container, Paper, Skeleton, Snackbar, Stack, Typography } from '@mui/material'
import { listarRegistrosPendentes } from '../api/registros'
import SolicitacaoManutencaoCard from '../components/solicitacoes/SolicitacaoManutencaoCard'
import SolicitacaoManutencaoDetalhesDialog from '../components/solicitacoes/SolicitacaoManutencaoDetalhesDialog'

function ListaCarregando() {
  return (
    <Box
      aria-label="Carregando solicitações de manutenção"
      sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 3 }}
    >
      {[1, 2, 3].map((item) => (
        <Paper key={item} variant="outlined" sx={{ p: 3 }}>
          <Stack spacing={1.5}>
            <Skeleton variant="text" width="55%" height={34} />
            <Skeleton variant="rounded" width={130} height={26} />
            <Skeleton variant="text" width="70%" />
            <Skeleton variant="text" width="45%" height={36} />
            <Skeleton variant="rounded" height={42} sx={{ mt: 1 }} />
          </Stack>
        </Paper>
      ))}
    </Box>
  )
}

function mensagemErroListagem(falha) {
  const status = falha.response?.status

  if (!falha.response) {
    return 'Não foi possível conectar ao servidor para carregar as solicitações.'
  }

  if (status === 403) {
    return 'Você não possui permissão para visualizar estas solicitações.'
  }

  if (status !== 401) {
    return 'Não foi possível carregar as solicitações de manutenção.'
  }

  return ''
}

export default function SolicitacoesManutencaoPage() {
  const [registros, setRegistros] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')
  const [registroSelecionado, setRegistroSelecionado] = useState(null)
  const [mensagemSucesso, setMensagemSucesso] = useState('')

  const carregarSolicitacoes = useCallback(async () => {
    setCarregando(true)
    setErro('')

    try {
      const resposta = await listarRegistrosPendentes()
      setRegistros(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setErro(mensagemErroListagem(falha))
    } finally {
      setCarregando(false)
    }
  }, [])

  useEffect(() => {
    carregarSolicitacoes()
  }, [carregarSolicitacoes])

  async function concluirResposta(acao) {
    await carregarSolicitacoes()
    setRegistroSelecionado(null)
    setMensagemSucesso(acao === 'aprovar' ? 'Registro aprovado com sucesso.' : 'Registro recusado.')
  }

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={4}>
        <Box>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Solicitações de manutenção
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Analise os registros enviados por empresas antes que façam parte do histórico do veículo.
          </Typography>
        </Box>

        {carregando && <ListaCarregando />}

        {!carregando && erro && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={carregarSolicitacoes}>
                Tentar novamente
              </Button>
            }
          >
            {erro}
          </Alert>
        )}

        {!carregando && !erro && registros.length === 0 && (
          <Paper variant="outlined" sx={{ py: { xs: 5, sm: 7 }, px: 3, textAlign: 'center' }}>
            <Typography variant="h6" fontWeight={800}>
              Você não possui solicitações de manutenção aguardando aprovação.
            </Typography>
          </Paper>
        )}

        {!carregando && !erro && registros.length > 0 && (
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
              gap: 3,
            }}
          >
            {registros.map((registro) => (
              <SolicitacaoManutencaoCard
                key={registro.id}
                registro={registro}
                aoVerDetalhes={setRegistroSelecionado}
              />
            ))}
          </Box>
        )}
      </Stack>

      <SolicitacaoManutencaoDetalhesDialog
        registro={registroSelecionado}
        aberto={Boolean(registroSelecionado)}
        aoFechar={() => setRegistroSelecionado(null)}
        aoResponder={concluirResposta}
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
