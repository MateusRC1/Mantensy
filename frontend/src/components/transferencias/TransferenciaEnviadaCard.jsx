import { Box, Button, Card, CardActions, CardContent, Chip, Stack, Typography } from '@mui/material'
import {
  apresentarStatusTransferencia,
  formatarDataHora,
  obterCorStatusTransferencia,
} from '../../utils/formatadores'

export default function TransferenciaEnviadaCard({ transferencia, aoCancelar }) {
  const pendente = transferencia.status === 'PENDENTE'

  return (
    <Card variant="outlined" sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
      <CardContent sx={{ p: 3, flexGrow: 1 }}>
        <Stack spacing={2}>
          <Box>
            <Typography component="h2" variant="h6" fontWeight={800}>
              {transferencia.marcaVeiculo} {transferencia.modeloVeiculo}
            </Typography>
            <Typography color="text.secondary" sx={{ mt: 0.25 }}>
              {transferencia.placaVeiculo}
            </Typography>
            <Chip
              label={apresentarStatusTransferencia(transferencia.status)}
              color={obterCorStatusTransferencia(transferencia.status)}
              size="small"
              sx={{ mt: 1.5, fontWeight: 700 }}
            />
          </Box>

          <Box>
            <Typography variant="body2" color="text.secondary">
              Enviada para
            </Typography>
            <Typography fontWeight={700}>{transferencia.nomeDestinatario}</Typography>
          </Box>

          <Typography variant="body2" color="text.secondary">
            Solicitada em {formatarDataHora(transferencia.dataSolicitacao)}
          </Typography>
        </Stack>
      </CardContent>

      {pendente && (
        <CardActions sx={{ px: 3, pb: 3, pt: 0 }}>
          <Button color="error" variant="outlined" onClick={() => aoCancelar(transferencia)} fullWidth>
            Cancelar transferência
          </Button>
        </CardActions>
      )}
    </Card>
  )
}
