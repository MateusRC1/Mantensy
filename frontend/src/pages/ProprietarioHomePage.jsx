import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Container,
  Grid,
  Paper,
  Skeleton,
  Stack,
  Typography,
} from '@mui/material'
import { Link } from 'react-router-dom'
import { listarMeusAlertas } from '../api/alertas'
import { listarRegistrosPendentes } from '../api/registros'
import { listarMeusVeiculos } from '../api/veiculos'
import DashboardAlertaCard from '../components/dashboard/DashboardAlertaCard'
import DashboardResumoCard from '../components/dashboard/DashboardResumoCard'
import VeiculoCard from '../components/veiculos/VeiculoCard'
import { useAuth } from '../contexts/AuthContext'

function CardsCarregando({ quantidade = 2 }) {
  return (
    <Grid container spacing={2} aria-label="Carregando informações">
      {Array.from({ length: quantidade }, (_, indice) => (
        <Grid key={indice} size={{ xs: 12, sm: 6 }}>
          <Paper variant="outlined" sx={{ p: 3 }}>
            <Skeleton variant="text" width="65%" height={32} />
            <Skeleton variant="text" width="40%" />
            <Skeleton variant="rounded" height={38} sx={{ mt: 2 }} />
          </Paper>
        </Grid>
      ))}
    </Grid>
  )
}

function mensagemQuantidadeSolicitacoes(quantidade) {
  return quantidade === 1
    ? 'Você possui 1 solicitação de manutenção aguardando análise.'
    : `Você possui ${quantidade} solicitações de manutenção aguardando análise.`
}

export default function ProprietarioHomePage() {
  const { usuario } = useAuth()
  const [veiculos, setVeiculos] = useState([])
  const [alertas, setAlertas] = useState([])
  const [solicitacoes, setSolicitacoes] = useState([])
  const [carregandoVeiculos, setCarregandoVeiculos] = useState(true)
  const [carregandoAlertas, setCarregandoAlertas] = useState(true)
  const [carregandoSolicitacoes, setCarregandoSolicitacoes] = useState(true)
  const [erroVeiculos, setErroVeiculos] = useState(false)
  const [erroAlertas, setErroAlertas] = useState(false)
  const [erroSolicitacoes, setErroSolicitacoes] = useState(false)

  const carregarVeiculos = useCallback(async () => {
    setCarregandoVeiculos(true)
    setErroVeiculos(false)
    try {
      const resposta = await listarMeusVeiculos()
      setVeiculos(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      if (falha.response?.status !== 401) setErroVeiculos(true)
      setVeiculos([])
    } finally {
      setCarregandoVeiculos(false)
    }
  }, [])

  const carregarAlertas = useCallback(async () => {
    setCarregandoAlertas(true)
    setErroAlertas(false)
    try {
      const resposta = await listarMeusAlertas()
      setAlertas(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      if (falha.response?.status !== 401) setErroAlertas(true)
      setAlertas([])
    } finally {
      setCarregandoAlertas(false)
    }
  }, [])

  const carregarSolicitacoes = useCallback(async () => {
    setCarregandoSolicitacoes(true)
    setErroSolicitacoes(false)
    try {
      const resposta = await listarRegistrosPendentes()
      setSolicitacoes(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      if (falha.response?.status !== 401) setErroSolicitacoes(true)
      setSolicitacoes([])
    } finally {
      setCarregandoSolicitacoes(false)
    }
  }, [])

  useEffect(() => {
    carregarVeiculos()
    carregarAlertas()
    carregarSolicitacoes()
  }, [carregarVeiculos, carregarAlertas, carregarSolicitacoes])

  const alertasPrioritarios = useMemo(
    () =>
      [...alertas]
        .sort((primeiro, segundo) => {
          const prioridadePrimeiro = primeiro.tipo === 'MANUTENCAO_VENCIDA' ? 0 : 1
          const prioridadeSegundo = segundo.tipo === 'MANUTENCAO_VENCIDA' ? 0 : 1
          return prioridadePrimeiro - prioridadeSegundo
        })
        .slice(0, 4),
    [alertas],
  )

  const primeiroNome = usuario?.nome?.trim().split(/\s+/)[0] || 'proprietário'
  const veiculosEmDestaque = veiculos.slice(0, 3)

  return (
    <Container component="main" maxWidth="xl" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          justifyContent="space-between"
          alignItems={{ xs: 'flex-start', sm: 'center' }}
          spacing={2}
        >
          <Box>
            <Typography component="h1" variant="h4" fontWeight={800}>
              Olá, {primeiroNome}
            </Typography>
            <Typography color="text.secondary" sx={{ mt: 0.5 }}>
              Confira a situação dos seus veículos.
            </Typography>
          </Box>
          <Button component={Link} to="/proprietario/indicadores" variant="outlined">
            Ver indicadores
          </Button>
        </Stack>

        <Grid container spacing={2.5}>
          <Grid size={{ xs: 12, sm: 6, md: 4 }}>
            <DashboardResumoCard
              titulo="Meus veículos"
              valor={veiculos.length}
              carregando={carregandoVeiculos}
              erro={erroVeiculos}
              textoAcao="Ver veículos"
              destino="/proprietario/veiculos"
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, md: 4 }}>
            <DashboardResumoCard
              titulo="Alertas ativos"
              valor={alertas.length}
              carregando={carregandoAlertas}
              erro={erroAlertas}
              textoAcao="Ver alertas"
              destino="/proprietario/alertas"
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, md: 4 }}>
            <DashboardResumoCard
              titulo="Solicitações pendentes"
              valor={solicitacoes.length}
              carregando={carregandoSolicitacoes}
              erro={erroSolicitacoes}
              textoAcao="Ver solicitações"
              destino="/proprietario/solicitacoes"
            />
          </Grid>
        </Grid>

        <Grid container spacing={3} alignItems="flex-start">
          <Grid size={{ xs: 12, md: 7 }}>
            <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 } }}>
              <Stack spacing={3}>
                <Stack
                  direction={{ xs: 'column', sm: 'row' }}
                  alignItems={{ xs: 'flex-start', sm: 'center' }}
                  justifyContent="space-between"
                  spacing={1}
                >
                  <Typography component="h2" variant="h5" fontWeight={800}>
                    Meus veículos
                  </Typography>
                  {!carregandoVeiculos && !erroVeiculos && veiculos.length > 3 && (
                    <Button component={Link} to="/proprietario/veiculos" size="small">
                      Ver todos os veículos
                    </Button>
                  )}
                </Stack>

                {carregandoVeiculos && <CardsCarregando quantidade={2} />}

                {!carregandoVeiculos && erroVeiculos && (
                  <Alert
                    severity="error"
                    action={
                      <Button color="inherit" size="small" onClick={carregarVeiculos}>
                        Tentar novamente
                      </Button>
                    }
                  >
                    Não foi possível carregar os veículos.
                  </Alert>
                )}

                {!carregandoVeiculos && !erroVeiculos && veiculos.length === 0 && (
                  <Stack spacing={2} alignItems="flex-start">
                    <Typography color="text.secondary">
                      Você ainda não possui veículos cadastrados.
                    </Typography>
                    <Button component={Link} to="/proprietario/veiculos" variant="contained">
                      Cadastrar veículo
                    </Button>
                  </Stack>
                )}

                {!carregandoVeiculos && !erroVeiculos && veiculosEmDestaque.length > 0 && (
                  <Grid container spacing={2}>
                    {veiculosEmDestaque.map((veiculo) => (
                      <Grid key={veiculo.id} size={{ xs: 12, sm: 6, lg: 4 }}>
                        <VeiculoCard veiculo={veiculo} />
                      </Grid>
                    ))}
                  </Grid>
                )}
              </Stack>
            </Paper>
          </Grid>

          <Grid size={{ xs: 12, md: 5 }}>
            <Paper
              id="alertas-dashboard"
              component="section"
              variant="outlined"
              sx={{ p: { xs: 2.5, sm: 3.5 }, scrollMarginTop: 88 }}
            >
              <Stack spacing={3}>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  Alertas que precisam de atenção
                </Typography>

                {carregandoAlertas && <CardsCarregando quantidade={2} />}

                {!carregandoAlertas && erroAlertas && (
                  <Alert
                    severity="error"
                    action={
                      <Button color="inherit" size="small" onClick={carregarAlertas}>
                        Tentar novamente
                      </Button>
                    }
                  >
                    Não foi possível carregar os alertas.
                  </Alert>
                )}

                {!carregandoAlertas && !erroAlertas && alertasPrioritarios.length === 0 && (
                  <Alert severity="success" variant="outlined">
                    Você não possui alertas de manutenção ativos.
                  </Alert>
                )}

                {!carregandoAlertas && !erroAlertas && alertasPrioritarios.length > 0 && (
                  <Grid container spacing={2}>
                    {alertasPrioritarios.map((alerta) => (
                      <Grid key={alerta.id} size={{ xs: 12, sm: 6, md: 12, lg: 6 }}>
                        <DashboardAlertaCard alerta={alerta} />
                      </Grid>
                    ))}
                  </Grid>
                )}
              </Stack>
            </Paper>
          </Grid>
        </Grid>

        {!carregandoSolicitacoes && !erroSolicitacoes && solicitacoes.length > 0 && (
          <Alert
            severity="info"
            action={
              <Button component={Link} to="/proprietario/solicitacoes" color="inherit" size="small">
                Analisar solicitações
              </Button>
            }
          >
            {mensagemQuantidadeSolicitacoes(solicitacoes.length)}
          </Alert>
        )}

        {!carregandoSolicitacoes && erroSolicitacoes && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={carregarSolicitacoes}>
                Tentar novamente
              </Button>
            }
          >
            Não foi possível carregar as solicitações pendentes.
          </Alert>
        )}
      </Stack>
    </Container>
  )
}
