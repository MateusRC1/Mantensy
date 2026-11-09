import { useMemo } from 'react'
import { Alert, Box, Button, Chip, Divider, List, ListItem, Paper, Skeleton, Stack, Typography } from '@mui/material'
import { Link } from 'react-router-dom'
import {
  apresentarOrigemQuilometragem,
  formatarDataHora,
  formatarQuilometragem,
} from '../../utils/formatadores'

function HistoricoCarregando() {
  return (
    <Stack spacing={2} aria-label="Carregando histórico de quilometragem">
      {[1, 2, 3].map((item) => (
        <Box key={item}>
          <Skeleton variant="text" width={150} height={32} />
          <Skeleton variant="text" width={190} />
          <Skeleton variant="rounded" width={130} height={24} sx={{ mt: 0.5 }} />
        </Box>
      ))}
    </Stack>
  )
}

export default function HistoricoQuilometragem({
  registros,
  carregando,
  erro,
  aoTentarNovamente,
  limite,
  compacto = false,
  linkHistoricoCompleto,
}) {
  const registrosOrdenados = useMemo(
    () =>
      [...registros].sort(
        (primeiro, segundo) => new Date(segundo.dataRegistro).getTime() - new Date(primeiro.dataRegistro).getTime(),
      ),
    [registros],
  )
  const registrosVisiveis = limite == null ? registrosOrdenados : registrosOrdenados.slice(0, limite)
  const possuiMaisRegistros = limite != null && registrosOrdenados.length > limite

  return (
    <Paper component="section" variant="outlined" sx={{ p: compacto ? { xs: 2.5, sm: 3 } : { xs: 3, sm: 4 } }}>
      <Typography component="h2" variant="h5" fontWeight={800} sx={{ mb: 3 }}>
        Histórico de quilometragem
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
        <Typography color="text.secondary">Ainda não há registros de quilometragem.</Typography>
      )}

      {!carregando && !erro && registrosOrdenados.length > 0 && (
        <List disablePadding aria-label="Histórico de quilometragem">
          {registrosVisiveis.map((registro, indice) => (
            <Box key={registro.id ?? `${registro.dataRegistro}-${indice}`}>
              {indice > 0 && <Divider />}
              <ListItem disableGutters sx={{ py: compacto ? 1.75 : 2.5 }}>
                <Stack spacing={0.75} alignItems="flex-start">
                  <Typography variant="h6" fontWeight={800}>
                    {formatarQuilometragem(registro.quilometragem)}
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    {formatarDataHora(registro.dataRegistro)}
                  </Typography>
                  <Chip label={apresentarOrigemQuilometragem(registro.origem)} size="small" variant="outlined" />
                </Stack>
              </ListItem>
            </Box>
          ))}
        </List>
      )}

      {!carregando && !erro && possuiMaisRegistros && linkHistoricoCompleto && (
        <Button component={Link} to={linkHistoricoCompleto} variant="text" sx={{ mt: 1 }}>
          Ver histórico completo
        </Button>
      )}
    </Paper>
  )
}
