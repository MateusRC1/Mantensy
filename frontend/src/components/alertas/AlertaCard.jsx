import { Box, Card, CardContent, Chip, Stack, Typography } from '@mui/material'
import {
  apresentarMotivoAlerta,
  apresentarTipoAlerta,
  formatarData,
  formatarQuilometragem,
} from '../../utils/formatadores'

export default function AlertaCard({ alerta, quilometragemAtual }) {
  const vencido = alerta.tipo === 'MANUTENCAO_VENCIDA'
  const cor = vencido ? 'error' : 'warning'

  return (
    <Card variant="outlined" sx={{ height: '100%', borderColor: `${cor}.main` }}>
      <CardContent sx={{ p: 3 }}>
        <Stack spacing={2.25}>
          <Box>
            <Typography component="h3" variant="h6" fontWeight={800}>
              {alerta.nomeItem}
            </Typography>
            <Chip
              label={apresentarTipoAlerta(alerta.tipo)}
              color={cor}
              variant={vencido ? 'filled' : 'outlined'}
              size="small"
              sx={{ mt: 1 }}
            />
          </Box>

          <Typography variant="body2" color="text.secondary">
            Critério: <strong>{apresentarMotivoAlerta(alerta.motivo)}</strong>
          </Typography>

          {(alerta.quilometragemLimite != null || alerta.dataLimite != null) && (
            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
                gap: 2,
              }}
            >
              {alerta.quilometragemLimite != null && (
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    Limite de quilometragem
                  </Typography>
                  <Typography fontWeight={800}>{formatarQuilometragem(alerta.quilometragemLimite)}</Typography>
                  <Typography variant="body2" color="text.secondary">
                    Atual: {formatarQuilometragem(quilometragemAtual)}
                  </Typography>
                </Box>
              )}

              {alerta.dataLimite != null && (
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    Data limite
                  </Typography>
                  <Typography fontWeight={800}>{formatarData(alerta.dataLimite)}</Typography>
                </Box>
              )}
            </Box>
          )}

          <Typography variant="caption" color="text.secondary">
            Alerta gerado em {formatarData(alerta.dataGeracao)}
          </Typography>
        </Stack>
      </CardContent>
    </Card>
  )
}
