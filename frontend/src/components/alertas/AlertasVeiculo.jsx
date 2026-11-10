import { useMemo } from 'react'
import { Alert, Box, Button, Chip, Paper, Skeleton, Stack, Typography } from '@mui/material'
import AlertaCard from './AlertaCard'

function AlertasCarregando() {
  return (
    <Box
      aria-label="Carregando alertas de manutenção"
      sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 2.5 }}
    >
      {[1, 2].map((item) => (
        <Paper key={item} variant="outlined" sx={{ p: 3 }}>
          <Skeleton variant="text" width="65%" height={32} />
          <Skeleton variant="rounded" width={140} height={26} sx={{ mt: 1 }} />
          <Skeleton variant="text" width="55%" sx={{ mt: 2 }} />
          <Skeleton variant="text" width="70%" />
          <Skeleton variant="text" width="45%" />
        </Paper>
      ))}
    </Box>
  )
}

export default function AlertasVeiculo({
  alertas,
  quilometragemAtual,
  carregando,
  erro,
  aoTentarNovamente,
  aoRegistrarManutencao,
}) {
  const alertasOrdenados = useMemo(
    () =>
      [...alertas].sort((primeiro, segundo) => {
        const prioridadePrimeiro = primeiro.tipo === 'MANUTENCAO_VENCIDA' ? 0 : 1
        const prioridadeSegundo = segundo.tipo === 'MANUTENCAO_VENCIDA' ? 0 : 1
        return prioridadePrimeiro - prioridadeSegundo
      }),
    [alertas],
  )

  return (
    <Paper component="section" variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        alignItems={{ xs: 'flex-start', sm: 'center' }}
        spacing={1.5}
        sx={{ mb: 3 }}
      >
        <Typography component="h2" variant="h5" fontWeight={800}>
          Alertas de manutenção
        </Typography>
        {!carregando && !erro && alertasOrdenados.length > 0 && (
          <Chip
            label={`${alertasOrdenados.length} ${alertasOrdenados.length === 1 ? 'alerta' : 'alertas'}`}
            size="small"
            color="primary"
            variant="outlined"
          />
        )}
      </Stack>

      {carregando && <AlertasCarregando />}

      {!carregando && erro && (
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
      )}

      {!carregando && !erro && alertasOrdenados.length === 0 && (
        <Alert severity="success" variant="outlined">
          Não há alertas de manutenção ativos para este veículo.
        </Alert>
      )}

      {!carregando && !erro && alertasOrdenados.length > 0 && (
        <Box
          aria-label="Alertas ativos do veículo"
          sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 2.5 }}
        >
          {alertasOrdenados.map((alerta) => (
            <AlertaCard
              key={alerta.id}
              alerta={alerta}
              quilometragemAtual={quilometragemAtual}
              aoRegistrarManutencao={aoRegistrarManutencao}
            />
          ))}
        </Box>
      )}
    </Paper>
  )
}
