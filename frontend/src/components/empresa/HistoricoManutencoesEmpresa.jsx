import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Divider,
  Paper,
  Stack,
  Typography,
} from '@mui/material'
import {
  apresentarTipoRegistro,
  formatarDataHora,
  formatarQuantidade,
  formatarQuilometragem,
} from '../../utils/formatadores'

export default function HistoricoManutencoesEmpresa({
  registros,
  carregando,
  erro,
  aoTentarNovamente,
}) {
  return (
    <Paper component="section" variant="outlined" sx={{ p: { xs: 3, sm: 4 }, minWidth: 0 }}>
      <Typography component="h2" variant="h5" fontWeight={800}>
        Histórico de manutenções
      </Typography>
      <Typography color="text.secondary" sx={{ mt: 0.5, mb: 3 }}>
        Últimos registros aprovados deste veículo.
      </Typography>

      {carregando && (
        <Stack direction="row" spacing={1.5} alignItems="center" role="status">
          <CircularProgress size={22} />
          <Typography color="text.secondary">Carregando histórico de manutenções...</Typography>
        </Stack>
      )}

      {!carregando && erro && (
        <Alert
          severity="error"
          action={(
            <Button color="inherit" size="small" onClick={aoTentarNovamente}>
              Tentar novamente
            </Button>
          )}
        >
          Não foi possível carregar o histórico de manutenções.
        </Alert>
      )}

      {!carregando && !erro && registros.length === 0 && (
        <Typography color="text.secondary">
          Nenhuma manutenção anterior encontrada para este veículo.
        </Typography>
      )}

      {!carregando && !erro && registros.length > 0 && (
        <Stack spacing={2.5}>
          {registros.map((registro, indiceRegistro) => (
            <Paper
              key={`${registro.data}-${registro.tipo}-${indiceRegistro}`}
              variant="outlined"
              sx={{ p: 2.5, minWidth: 0 }}
            >
              <Stack spacing={1.75}>
                <Box>
                  <Chip
                    label={apresentarTipoRegistro(registro.tipo)}
                    size="small"
                    color="primary"
                    variant="outlined"
                  />
                  <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
                    {formatarDataHora(registro.data)}
                  </Typography>
                  <Typography fontWeight={700}>
                    {formatarQuilometragem(registro.quilometragem)}
                  </Typography>
                </Box>

                <Divider />

                <Stack spacing={1.25}>
                  {registro.itens.map((item, indiceItem) => (
                    <Box key={`${item.nomeItem}-${indiceItem}`} sx={{ minWidth: 0 }}>
                      <Typography fontWeight={700} sx={{ overflowWrap: 'anywhere' }}>
                        {item.nomeItem}
                      </Typography>
                      <Typography variant="body2" color="text.secondary">
                        Quantidade: {formatarQuantidade(item.quantidade)}
                      </Typography>
                    </Box>
                  ))}
                </Stack>
              </Stack>
            </Paper>
          ))}
        </Stack>
      )}
    </Paper>
  )
}
