import { useCallback, useEffect, useMemo, useState } from 'react'
import { Alert, Button, Container, Grid, Paper, Skeleton, Stack, Typography } from '@mui/material'
import { listarMeusAlertas } from '../api/alertas'
import DashboardAlertaCard from '../components/dashboard/DashboardAlertaCard'

function AlertasCarregando() {
  return (
    <Grid container spacing={2.5} aria-label="Carregando alertas">
      {[1, 2, 3].map((item) => (
        <Grid key={item} size={{ xs: 12, sm: 6, lg: 4 }}>
          <Paper variant="outlined" sx={{ p: 3 }}>
            <Skeleton variant="text" width="65%" height={34} />
            <Skeleton variant="rounded" width={145} height={25} sx={{ mt: 1 }} />
            <Skeleton variant="text" width="55%" sx={{ mt: 2 }} />
            <Skeleton variant="text" width="75%" />
          </Paper>
        </Grid>
      ))}
    </Grid>
  )
}

export default function AlertasProprietarioPage() {
  const [alertas, setAlertas] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState(false)

  const carregarAlertas = useCallback(async () => {
    setCarregando(true)
    setErro(false)
    try {
      const resposta = await listarMeusAlertas()
      setAlertas(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      if (falha.response?.status !== 401) setErro(true)
      setAlertas([])
    } finally {
      setCarregando(false)
    }
  }, [])

  useEffect(() => {
    carregarAlertas()
  }, [carregarAlertas])

  const alertasOrdenados = useMemo(
    () =>
      [...alertas].sort((primeiro, segundo) => {
        const prioridadePrimeiro = primeiro.tipo === 'MANUTENCAO_VENCIDA' ? 0 : 1
        const prioridadeSegundo = segundo.tipo === 'MANUTENCAO_VENCIDA' ? 0 : 1
        if (prioridadePrimeiro !== prioridadeSegundo) return prioridadePrimeiro - prioridadeSegundo
        return new Date(segundo.dataGeracao) - new Date(primeiro.dataGeracao)
      }),
    [alertas],
  )

  return (
    <Container component="main" maxWidth="xl" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <div>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Alertas
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Acompanhe as manutenções próximas e vencidas dos seus veículos.
          </Typography>
        </div>

        {carregando && <AlertasCarregando />}

        {!carregando && erro && (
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

        {!carregando && !erro && alertasOrdenados.length === 0 && (
          <Alert severity="success" variant="outlined">
            Você não possui alertas de manutenção ativos.
          </Alert>
        )}

        {!carregando && !erro && alertasOrdenados.length > 0 && (
          <Grid container spacing={2.5}>
            {alertasOrdenados.map((alerta) => (
              <Grid key={alerta.id} size={{ xs: 12, sm: 6, lg: 4 }}>
                <DashboardAlertaCard alerta={alerta} />
              </Grid>
            ))}
          </Grid>
        )}
      </Stack>
    </Container>
  )
}
