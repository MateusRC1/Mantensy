import { Box, Paper, Stack, Typography } from '@mui/material'
import {
  formatarData,
  formatarMoeda,
  formatarQuantidade,
  formatarQuilometragem,
} from '../../utils/formatadores'

function apresentarMeses(valor) {
  return `${valor} ${valor === 1 ? 'mês' : 'meses'}`
}

export default function ItemRegistroDetalhes({ item }) {
  const subtotal = Number(item.quantidade) * Number(item.valorUnitario)

  return (
    <Paper variant="outlined" sx={{ p: 2.5 }}>
      <Stack spacing={1.75}>
        <Typography component="h4" variant="h6" fontWeight={800}>
          {item.nomeItem}
        </Typography>

        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, minmax(0, 1fr))' },
            gap: 1.5,
          }}
        >
          <Box>
            <Typography variant="caption" color="text.secondary">
              Quantidade
            </Typography>
            <Typography fontWeight={700}>{formatarQuantidade(item.quantidade)}</Typography>
          </Box>
          <Box>
            <Typography variant="caption" color="text.secondary">
              Valor unitário
            </Typography>
            <Typography fontWeight={700}>{formatarMoeda(item.valorUnitario)}</Typography>
          </Box>
          <Box>
            <Typography variant="caption" color="text.secondary">
              Subtotal
            </Typography>
            <Typography fontWeight={800}>{formatarMoeda(subtotal)}</Typography>
          </Box>
        </Box>

        {(item.intervaloKm != null || item.intervaloMeses != null) && (
          <Box>
            <Typography variant="subtitle2" fontWeight={800} gutterBottom>
              Intervalos recomendados
            </Typography>
            {item.intervaloKm != null && (
              <Typography variant="body2" color="text.secondary">
                Quilometragem: {formatarQuilometragem(item.intervaloKm)}
              </Typography>
            )}
            {item.intervaloMeses != null && (
              <Typography variant="body2" color="text.secondary">
                Tempo: {apresentarMeses(item.intervaloMeses)}
              </Typography>
            )}
          </Box>
        )}

        {(item.quilometragemLimite != null || item.dataLimite != null) && (
          <Box>
            <Typography variant="subtitle2" fontWeight={800} gutterBottom>
              Próxima manutenção
            </Typography>
            {item.quilometragemLimite != null && (
              <Typography variant="body2" color="text.secondary">
                Limite estimado: {formatarQuilometragem(item.quilometragemLimite)}
              </Typography>
            )}
            {item.dataLimite != null && (
              <Typography variant="body2" color="text.secondary">
                Data estimada: {formatarData(item.dataLimite)}
              </Typography>
            )}
          </Box>
        )}
      </Stack>
    </Paper>
  )
}
