import { useCallback, useEffect, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Container,
  Paper,
  Skeleton,
  Snackbar,
  Stack,
  Typography,
} from '@mui/material'
import { useLocation, useNavigate } from 'react-router-dom'
import { listarMeusVeiculos } from '../api/veiculos'
import VeiculoCadastroDialog from '../components/veiculos/VeiculoCadastroDialog'
import VeiculoCard from '../components/veiculos/VeiculoCard'

function ListaCarregando() {
  return (
    <Box
      aria-label="Carregando veículos"
      sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))', gap: 3 }}
    >
      {[1, 2, 3].map((item) => (
        <Paper key={item} variant="outlined" sx={{ overflow: 'hidden' }}>
          <Skeleton variant="rectangular" height={155} />
          <Box sx={{ p: 3 }}>
            <Skeleton variant="text" width="65%" height={32} />
            <Skeleton variant="rounded" width={92} height={26} sx={{ my: 1.5 }} />
            <Skeleton variant="text" width="45%" />
            <Skeleton variant="text" width="58%" height={32} />
            <Skeleton variant="rounded" height={42} sx={{ mt: 2 }} />
          </Box>
        </Paper>
      ))}
    </Box>
  )
}

export default function MeusVeiculosPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const [veiculos, setVeiculos] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')
  const [dialogAberto, setDialogAberto] = useState(false)
  const [mensagemSucesso, setMensagemSucesso] = useState(location.state?.mensagem || '')

  const carregarVeiculos = useCallback(async () => {
    setCarregando(true)
    setErro('')

    try {
      const resposta = await listarMeusVeiculos()
      setVeiculos(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      const status = falha.response?.status

      if (!falha.response) {
        setErro('Não foi possível conectar ao servidor para carregar seus veículos.')
      } else if (status === 403) {
        setErro('Você não possui permissão para acessar estes veículos.')
      } else if (status !== 401) {
        setErro('Não foi possível carregar seus veículos. Tente novamente.')
      }
    } finally {
      setCarregando(false)
    }
  }, [])

  useEffect(() => {
    carregarVeiculos()
  }, [carregarVeiculos])

  useEffect(() => {
    if (!location.state?.mensagem) return
    navigate(location.pathname, { replace: true, state: null })
  }, [location.pathname, location.state, navigate])

  function concluirCadastro(veiculo, opcoes = {}) {
    setVeiculos((atuais) => {
      const existente = atuais.find((item) => item.id === veiculo.id)
      if (!existente) {
        return [...atuais, { ...veiculo, fotoVersao: veiculo.possuiFoto ? 1 : 0 }]
      }

      return atuais.map((item) => item.id === veiculo.id
        ? { ...item, ...veiculo, fotoVersao: (item.fotoVersao || 0) + 1 }
        : item)
    })
    if (!opcoes.manterAberto) setDialogAberto(false)
    setMensagemSucesso(opcoes.mensagem || 'Veículo cadastrado com sucesso.')
  }

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={4}>
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          justifyContent="space-between"
          alignItems={{ xs: 'stretch', sm: 'center' }}
          spacing={2}
        >
          <Box>
            <Typography component="h1" variant="h4" fontWeight={800}>
              Meus Veículos
            </Typography>
            <Typography color="text.secondary" sx={{ mt: 0.5 }}>
              Consulte e cadastre os veículos vinculados à sua conta.
            </Typography>
          </Box>
          <Button variant="contained" onClick={() => setDialogAberto(true)}>
            Novo veículo
          </Button>
        </Stack>

        {carregando && <ListaCarregando />}

        {!carregando && erro && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={carregarVeiculos}>
                Tentar novamente
              </Button>
            }
          >
            {erro}
          </Alert>
        )}

        {!carregando && !erro && veiculos.length === 0 && (
          <Paper variant="outlined" sx={{ py: { xs: 5, sm: 7 }, px: 3, textAlign: 'center' }}>
            <Typography variant="h6" fontWeight={800}>
              Você ainda não possui veículos cadastrados.
            </Typography>
            <Typography color="text.secondary" sx={{ mt: 1, mb: 3 }}>
              Cadastre seu primeiro veículo para começar.
            </Typography>
            <Button variant="contained" onClick={() => setDialogAberto(true)}>
              Cadastrar primeiro veículo
            </Button>
          </Paper>
        )}

        {!carregando && !erro && veiculos.length > 0 && (
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))',
              gap: 3,
            }}
          >
            {veiculos.map((veiculo) => (
              <VeiculoCard key={veiculo.id} veiculo={veiculo} />
            ))}
          </Box>
        )}
      </Stack>

      <VeiculoCadastroDialog
        aberto={dialogAberto}
        aoFechar={() => setDialogAberto(false)}
        aoCadastrar={concluirCadastro}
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
