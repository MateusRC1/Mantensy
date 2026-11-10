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
import {
  apresentarEmpresaRegistro,
  apresentarOrigemRegistro,
  apresentarTipoRegistro,
  formatarDataHora,
  formatarMoeda,
  formatarQuilometragem,
} from '../../utils/formatadores'
import ItemRegistroDetalhes from './ItemRegistroDetalhes'

export default function RegistroManutencaoDetalhesDialog({ registro, aberto, aoFechar }) {
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))

  if (!registro) return null

  const empresa = apresentarEmpresaRegistro(registro)
  const observacao = registro.observacao?.trim()
  const itens = Array.isArray(registro.itens) ? registro.itens : []

  return (
    <Dialog open={aberto} onClose={aoFechar} fullWidth maxWidth="md" fullScreen={telaPequena}>
      <DialogTitle fontWeight={800}>Detalhes do registro</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={3}>
          <Box>
            <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={1.5}>
              <Box>
                <Chip label={apresentarTipoRegistro(registro.tipo)} color="primary" variant="outlined" />
                <Typography color="text.secondary" sx={{ mt: 1.25 }}>
                  {formatarDataHora(registro.data)}
                </Typography>
              </Box>
              <Typography variant="h5" fontWeight={800} color="secondary.main">
                {formatarMoeda(registro.valorTotal)}
              </Typography>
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
                  Quilometragem
                </Typography>
                <Typography fontWeight={700}>{formatarQuilometragem(registro.quilometragem)}</Typography>
              </Box>
              <Box>
                <Typography variant="caption" color="text.secondary">
                  Origem
                </Typography>
                <Typography fontWeight={700}>{apresentarOrigemRegistro(registro.origem)}</Typography>
                {empresa && <Typography color="text.secondary">{empresa}</Typography>}
              </Box>
            </Box>
          </Box>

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
        <Button variant="contained" onClick={aoFechar}>
          Fechar
        </Button>
      </DialogActions>
    </Dialog>
  )
}
