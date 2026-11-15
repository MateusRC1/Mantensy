import { Box, Button, Card, CardActions, CardContent, Chip, Stack, Typography } from '@mui/material'
import {
  apresentarDescricaoStatusRegistro,
  apresentarStatusRegistro,
  apresentarTipoRegistro,
  formatarDataHora,
  formatarMoeda,
  formatarQuilometragem,
  obterCorStatusRegistro,
} from '../../utils/formatadores'

export default function RegistroEnviadoCard({ registro, aoVerDetalhes }) {
  const observacao = registro.observacao?.trim()
  const marcaModelo = [registro.marcaVeiculo, registro.modeloVeiculo]
    .map((valor) => valor?.trim())
    .filter(Boolean)
    .join(' ')

  return (
    <Card variant="outlined" sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
      <CardContent sx={{ p: 3, flexGrow: 1 }}>
        <Stack spacing={2.25}>
          <Stack direction="row" justifyContent="space-between" alignItems="flex-start" spacing={1.5}>
            <Box sx={{ minWidth: 0, flex: 1 }}>
              <Typography variant="caption" color="text.secondary">
                Veículo
              </Typography>
              <Typography component="h2" variant="h6" fontWeight={800} sx={{ overflowWrap: 'anywhere' }}>
                {marcaModelo || 'Veículo não identificado'}
              </Typography>
              <Typography variant="body2" color="text.secondary" fontWeight={700} sx={{ overflowWrap: 'anywhere' }}>
                {registro.placaVeiculo || 'Placa não informada'}
              </Typography>
            </Box>
            <Chip
              label={apresentarStatusRegistro(registro.status)}
              color={obterCorStatusRegistro(registro.status)}
              size="small"
              variant={registro.status === 'PENDENTE_APROVACAO' ? 'outlined' : 'filled'}
              sx={{ flexShrink: 0 }}
            />
          </Stack>

          <Box>
            <Typography fontWeight={800}>{apresentarTipoRegistro(registro.tipo)}</Typography>
            <Typography variant="body2" color="text.secondary">
              {formatarDataHora(registro.data)}
            </Typography>
            <Typography variant="body2" color="text.secondary">
              {formatarQuilometragem(registro.quilometragem)}
            </Typography>
          </Box>

          <Typography variant="h5" color="secondary.main" fontWeight={800}>
            {formatarMoeda(registro.valorTotal)}
          </Typography>

          <Box>
            <Typography variant="body2" fontWeight={700}>
              {apresentarDescricaoStatusRegistro(registro.status)}
            </Typography>
            {registro.dataRespostaProprietario && (
              <Typography variant="caption" color="text.secondary">
                Respondido em {formatarDataHora(registro.dataRespostaProprietario)}
              </Typography>
            )}
          </Box>

          {observacao && (
            <Typography
              variant="body2"
              color="text.secondary"
              sx={{ display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}
            >
              {observacao}
            </Typography>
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
