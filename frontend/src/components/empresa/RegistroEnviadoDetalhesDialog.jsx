import {
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Paper,
  Stack,
  Typography,
  useMediaQuery,
} from '@mui/material'
import { useTheme } from '@mui/material/styles'
import {
  apresentarDescricaoStatusRegistro,
  apresentarStatusRegistro,
  apresentarTipoRegistro,
  formatarData,
  formatarDataHora,
  formatarMoeda,
  formatarQuantidade,
  formatarQuilometragem,
  obterCorStatusRegistro,
} from '../../utils/formatadores'

function apresentarMeses(valor) {
  return `${valor} ${valor === 1 ? 'mês' : 'meses'}`
}

function ItemRegistro({ item }) {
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
              Referências calculadas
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

export default function RegistroEnviadoDetalhesDialog({ registro, aberto, aoFechar }) {
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))

  if (!registro) return null

  const itens = Array.isArray(registro.itens) ? registro.itens : []
  const observacao = registro.observacao?.trim()

  return (
    <Dialog open={aberto} onClose={aoFechar} fullWidth maxWidth="md" fullScreen={telaPequena}>
      <DialogTitle fontWeight={800}>Detalhes do registro enviado</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={3}>
          <Box>
            <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={1.5}>
              <Box>
                <Typography variant="caption" color="text.secondary">
                  Veículo
                </Typography>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  {registro.placaVeiculo || 'Placa não informada'}
                </Typography>
                <Typography color="text.secondary" sx={{ mt: 0.5 }}>
                  {apresentarTipoRegistro(registro.tipo)}
                </Typography>
              </Box>
              <Stack alignItems={{ xs: 'flex-start', sm: 'flex-end' }} spacing={1}>
                <Chip
                  label={apresentarStatusRegistro(registro.status)}
                  color={obterCorStatusRegistro(registro.status)}
                />
                <Typography variant="h5" fontWeight={800} color="secondary.main">
                  {formatarMoeda(registro.valorTotal)}
                </Typography>
              </Stack>
            </Stack>

            <Divider sx={{ my: 2.5 }} />

            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
                gap: 2,
              }}
            >
              <Box>
                <Typography variant="caption" color="text.secondary">
                  Data do serviço
                </Typography>
                <Typography fontWeight={700}>{formatarDataHora(registro.data)}</Typography>
              </Box>
              <Box>
                <Typography variant="caption" color="text.secondary">
                  Quilometragem
                </Typography>
                <Typography fontWeight={700}>{formatarQuilometragem(registro.quilometragem)}</Typography>
              </Box>
              {registro.dataRespostaProprietario && (
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    Resposta do proprietário
                  </Typography>
                  <Typography fontWeight={700}>{formatarDataHora(registro.dataRespostaProprietario)}</Typography>
                </Box>
              )}
            </Box>
          </Box>

          <Typography color="text.secondary">
            {apresentarDescricaoStatusRegistro(registro.status)}
          </Typography>

          {observacao && (
            <Box component="section">
              <Typography component="h3" variant="h6" fontWeight={800} gutterBottom>
                Observações
              </Typography>
              <Typography color="text.secondary" sx={{ whiteSpace: 'pre-wrap' }}>
                {observacao}
              </Typography>
            </Box>
          )}

          <Box component="section">
            <Typography component="h3" variant="h6" fontWeight={800} sx={{ mb: 2 }}>
              Itens
            </Typography>
            {itens.length === 0 ? (
              <Typography color="text.secondary">Nenhum item informado.</Typography>
            ) : (
              <Stack spacing={2}>
                {itens.map((item, indice) => (
                  <ItemRegistro key={item.id ?? `${item.nomeItem}-${indice}`} item={item} />
                ))}
              </Stack>
            )}
          </Box>
        </Stack>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={aoFechar}>Fechar</Button>
      </DialogActions>
    </Dialog>
  )
}
