import { Box, Button, Card, CardActions, CardContent, Chip, Stack, Typography } from '@mui/material'
import {
  apresentarEmpresaRegistro,
  apresentarOrigemRegistro,
  apresentarTipoRegistro,
  formatarDataHora,
  formatarMoeda,
  formatarQuilometragem,
} from '../../utils/formatadores'

export default function RegistroManutencaoCard({ registro, aoVerDetalhes }) {
  const empresa = apresentarEmpresaRegistro(registro)
  const observacao = registro.observacao?.trim()

  return (
    <Card variant="outlined" sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
      <CardContent sx={{ p: 3, flexGrow: 1 }}>
        <Stack spacing={2.25}>
          <Box>
            <Chip label={apresentarTipoRegistro(registro.tipo)} size="small" color="primary" variant="outlined" />
            <Typography variant="body2" color="text.secondary" sx={{ mt: 1.25 }}>
              {formatarDataHora(registro.data)}
            </Typography>
            <Typography fontWeight={700}>{formatarQuilometragem(registro.quilometragem)}</Typography>
          </Box>

          <Typography variant="h5" color="secondary.main" fontWeight={800}>
            {formatarMoeda(registro.valorTotal)}
          </Typography>

          <Box>
            <Typography variant="body2" color="text.secondary">
              {apresentarOrigemRegistro(registro.origem)}
            </Typography>
            {empresa && (
              <Typography fontWeight={700} sx={{ mt: 0.25 }}>
                {empresa}
              </Typography>
            )}
          </Box>

          {observacao && (
            <Box>
              <Typography variant="caption" color="text.secondary">
                Observação
              </Typography>
              <Typography
                variant="body2"
                sx={{ display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}
              >
                {observacao}
              </Typography>
            </Box>
          )}
        </Stack>
      </CardContent>

      <CardActions sx={{ px: 3, pb: 3, pt: 0 }}>
        <Button variant="outlined" fullWidth onClick={() => aoVerDetalhes(registro)}>
          Ver detalhes
        </Button>
      </CardActions>
    </Card>
  )
}
