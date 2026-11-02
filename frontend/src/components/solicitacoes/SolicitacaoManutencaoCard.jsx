import { Box, Button, Card, CardActions, CardContent, Chip, Stack, Typography } from '@mui/material'
import {
  apresentarTipoRegistro,
  formatarDataHora,
  formatarMoeda,
  formatarQuilometragem,
} from '../../utils/formatadores'

function apresentarEmpresa(registro) {
  return registro.nomeFantasiaEmpresa?.trim() || 'Uma empresa'
}

export default function SolicitacaoManutencaoCard({ registro, aoVerDetalhes }) {
  const observacao = registro.observacao?.trim()
  const quantidadeItens = Array.isArray(registro.itens) ? registro.itens.length : 0

  return (
    <Card variant="outlined" sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
      <CardContent sx={{ p: 3, flexGrow: 1 }}>
        <Stack spacing={2.25}>
          <Stack direction="row" justifyContent="space-between" alignItems="flex-start" spacing={1.5}>
            <Box>
              <Typography variant="caption" color="text.secondary">
                Veículo
              </Typography>
              <Typography component="h2" variant="h6" fontWeight={800}>
                {registro.placaVeiculo || 'Placa não informada'}
              </Typography>
            </Box>
            <Chip label={apresentarTipoRegistro(registro.tipo)} size="small" color="primary" variant="outlined" />
          </Stack>

          <Box>
            <Typography variant="body2" color="text.secondary">
              {formatarDataHora(registro.data)}
            </Typography>
            <Typography fontWeight={700}>{formatarQuilometragem(registro.quilometragem)}</Typography>
          </Box>

          <Typography variant="h5" color="secondary.main" fontWeight={800}>
            {formatarMoeda(registro.valorTotal)}
          </Typography>

          <Box>
            <Typography variant="caption" color="text.secondary">
              Enviado por
            </Typography>
            <Typography fontWeight={700}>{apresentarEmpresa(registro)}</Typography>
          </Box>

          <Typography variant="body2" color="text.secondary">
            {quantidadeItens} {quantidadeItens === 1 ? 'item' : 'itens'}
          </Typography>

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
