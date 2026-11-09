import { Box, Button, Card, CardActions, CardContent, Chip, Stack, Typography } from '@mui/material'
import { Link } from 'react-router-dom'
import {
  apresentarMotivoAlerta,
  apresentarTipoAlerta,
  formatarData,
  formatarQuilometragem,
} from '../../utils/formatadores'

export default function DashboardAlertaCard({ alerta }) {
  const vencido = alerta.tipo === 'MANUTENCAO_VENCIDA'
  const cor = vencido ? 'error' : 'warning'

  return (
    <Card
      variant="outlined"
      sx={{ height: '100%', display: 'flex', flexDirection: 'column', borderColor: `${cor}.main` }}
    >
      <CardContent sx={{ p: 2.5, flexGrow: 1 }}>
        <Stack spacing={1.5}>
          <Box>
            <Typography component="h3" fontWeight={800}>
              {alerta.nomeItem}
            </Typography>
            <Chip
              label={apresentarTipoAlerta(alerta.tipo)}
              color={cor}
              variant={vencido ? 'filled' : 'outlined'}
              size="small"
              sx={{ mt: 0.75 }}
            />
          </Box>

          <Typography variant="body2" color="text.secondary">
            Critério: <strong>{apresentarMotivoAlerta(alerta.motivo)}</strong>
          </Typography>

          {(alerta.quilometragemLimite != null || alerta.dataLimite != null) && (
            <Stack direction="row" flexWrap="wrap" gap={2}>
              {alerta.quilometragemLimite != null && (
                <Box>
                  <Typography variant="caption" color="text.secondary" display="block">
                    Limite
                  </Typography>
                  <Typography variant="body2" fontWeight={800}>
                    {formatarQuilometragem(alerta.quilometragemLimite)}
                  </Typography>
                </Box>
              )}
              {alerta.dataLimite != null && (
                <Box>
                  <Typography variant="caption" color="text.secondary" display="block">
                    Data limite
                  </Typography>
                  <Typography variant="body2" fontWeight={800}>
                    {formatarData(alerta.dataLimite)}
                  </Typography>
                </Box>
              )}
            </Stack>
          )}
        </Stack>
      </CardContent>

      {alerta.veiculoId != null && (
        <CardActions sx={{ px: 2.5, pb: 2, pt: 0 }}>
          <Button component={Link} to={`/proprietario/veiculos/${alerta.veiculoId}`} size="small">
            Ver veículo
          </Button>
        </CardActions>
      )}
    </Card>
  )
}
