import { useMemo, useState } from 'react'
import { Alert, Box, Button, Paper, Skeleton, Stack, Typography } from '@mui/material'
import { Link } from 'react-router-dom'
import RegistroManutencaoCard from './RegistroManutencaoCard'
import RegistroManutencaoDetalhesDialog from './RegistroManutencaoDetalhesDialog'

function HistoricoCarregando() {
  return (
    <Box
      aria-label="Carregando histórico de manutenções"
      sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 2.5 }}
    >
      {[1, 2].map((item) => (
        <Paper key={item} variant="outlined" sx={{ p: 3 }}>
          <Skeleton variant="rounded" width={120} height={26} />
          <Skeleton variant="text" width="65%" sx={{ mt: 1 }} />
          <Skeleton variant="text" width="48%" />
          <Skeleton variant="text" width="55%" height={38} sx={{ mt: 1 }} />
          <Skeleton variant="rounded" height={42} sx={{ mt: 3 }} />
        </Paper>
      ))}
    </Box>
  )
}

export default function HistoricoManutencoes({
  registros,
  carregando,
  erro,
  aoTentarNovamente,
  limite,
  linkHistoricoCompleto,
}) {
  const [registroSelecionado, setRegistroSelecionado] = useState(null)
  const registrosOrdenados = useMemo(
    () => [...registros].sort((primeiro, segundo) => new Date(segundo.data).getTime() - new Date(primeiro.data).getTime()),
    [registros],
  )
  const registrosVisiveis = limite == null ? registrosOrdenados : registrosOrdenados.slice(0, limite)
  const possuiMaisRegistros = limite != null && registrosOrdenados.length > limite

  return (
    <Paper component="section" variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
      <Typography component="h2" variant="h5" fontWeight={800} sx={{ mb: 3 }}>
        Histórico de manutenções
      </Typography>

      {carregando && <HistoricoCarregando />}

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

      {!carregando && !erro && registrosOrdenados.length === 0 && (
        <Typography color="text.secondary">
          Ainda não existem manutenções registradas para este veículo.
        </Typography>
      )}

      {!carregando && !erro && registrosOrdenados.length > 0 && (
        <Box
          aria-label="Histórico de manutenções"
          sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 2.5 }}
        >
          {registrosVisiveis.map((registro) => (
            <RegistroManutencaoCard
              key={registro.id}
              registro={registro}
              aoVerDetalhes={setRegistroSelecionado}
            />
          ))}
        </Box>
      )}

      {!carregando && !erro && possuiMaisRegistros && linkHistoricoCompleto && (
        <Button component={Link} to={linkHistoricoCompleto} variant="text" sx={{ mt: 3 }}>
          Ver histórico completo
        </Button>
      )}

      <RegistroManutencaoDetalhesDialog
        registro={registroSelecionado}
        aberto={Boolean(registroSelecionado)}
        aoFechar={() => setRegistroSelecionado(null)}
      />
    </Paper>
  )
}
