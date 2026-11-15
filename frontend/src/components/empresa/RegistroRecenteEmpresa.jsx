import { Box, Button, Chip, Paper, Stack, Typography } from '@mui/material'
import {
  apresentarStatusRegistro,
  apresentarTipoRegistro,
  formatarData,
  formatarMoeda,
  obterCorStatusRegistro,
} from '../../utils/formatadores'

export default function RegistroRecenteEmpresa({ registro, aoVerDetalhes }) {
  const marcaModelo = [registro.marcaVeiculo, registro.modeloVeiculo]
    .map((valor) => valor?.trim())
    .filter(Boolean)
    .join(' ')

  return (
    <Paper component="article" variant="outlined" sx={{ p: 2.25 }}>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        justifyContent="space-between"
        alignItems={{ xs: 'stretch', sm: 'center' }}
        spacing={2}
      >
        <Stack direction="row" spacing={2} alignItems="flex-start" sx={{ minWidth: 0 }}>
          <Box sx={{ minWidth: 0, flexGrow: 1 }}>
            <Typography component="h3" fontWeight={800} sx={{ overflowWrap: 'anywhere' }}>
              {marcaModelo || 'Veículo não identificado'}
            </Typography>
            <Typography variant="body2" color="text.secondary" fontWeight={700} sx={{ overflowWrap: 'anywhere' }}>
              {registro.placaVeiculo || 'Placa não informada'}
            </Typography>
            <Typography variant="body2" color="text.secondary">
              {apresentarTipoRegistro(registro.tipo)} · {formatarData(registro.data)}
            </Typography>
            <Typography variant="body2" fontWeight={800} color="secondary.main" sx={{ mt: 0.5 }}>
              {formatarMoeda(registro.valorTotal)}
            </Typography>
          </Box>
          <Chip
            label={apresentarStatusRegistro(registro.status)}
            color={obterCorStatusRegistro(registro.status)}
            variant={registro.status === 'PENDENTE_APROVACAO' ? 'outlined' : 'filled'}
            size="small"
            sx={{ flexShrink: 0 }}
          />
        </Stack>

        <Button variant="outlined" size="small" onClick={() => aoVerDetalhes(registro)}>
          Ver detalhes
        </Button>
      </Stack>
    </Paper>
  )
}
