import {
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Stack,
  Typography,
  useMediaQuery,
} from '@mui/material'
import { useTheme } from '@mui/material/styles'
import ItemRegistroDetalhes from '../registros/ItemRegistroDetalhes'
import {
  apresentarDescricaoStatusRegistro,
  apresentarStatusRegistro,
  apresentarTipoRegistro,
  formatarDataHora,
  formatarMoeda,
  formatarQuilometragem,
  obterCorStatusRegistro,
} from '../../utils/formatadores'

export default function RegistroEnviadoDetalhesDialog({ registro, aberto, aoFechar }) {
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))

  if (!registro) return null

  const itens = Array.isArray(registro.itens) ? registro.itens : []
  const observacao = registro.observacao?.trim()
  const marcaModelo = [registro.marcaVeiculo, registro.modeloVeiculo]
    .map((valor) => valor?.trim())
    .filter(Boolean)
    .join(' ')

  return (
    <Dialog open={aberto} onClose={aoFechar} fullWidth maxWidth="md" fullScreen={telaPequena}>
      <DialogTitle fontWeight={800}>Detalhes do registro enviado</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={3}>
          <Box>
            <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={1.5}>
              <Box sx={{ minWidth: 0 }}>
                <Typography variant="caption" color="text.secondary">
                  Veículo
                </Typography>
                <Typography component="h2" variant="h5" fontWeight={800} sx={{ overflowWrap: 'anywhere' }}>
                  {marcaModelo || 'Veículo não identificado'}
                </Typography>
                <Typography color="text.secondary" fontWeight={700} sx={{ overflowWrap: 'anywhere' }}>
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
                  <ItemRegistroDetalhes key={item.id ?? `${item.nomeItem}-${indice}`} item={item} />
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
