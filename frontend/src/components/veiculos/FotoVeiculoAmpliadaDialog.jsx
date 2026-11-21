import { Button, Dialog, DialogActions, DialogContent, DialogTitle, Box, useMediaQuery } from '@mui/material'
import { useTheme } from '@mui/material/styles'

export default function FotoVeiculoAmpliadaDialog({ aberto, url, alt, aoFechar }) {
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))

  return (
    <Dialog open={aberto} onClose={aoFechar} fullWidth maxWidth="lg" fullScreen={telaPequena}>
      <DialogTitle fontWeight={800}>Foto do veículo</DialogTitle>
      <DialogContent dividers sx={{ p: { xs: 1, sm: 2 }, bgcolor: '#061A40' }}>
        {url && (
          <Box
            component="img"
            src={url}
            alt={alt}
            sx={{
              width: '100%',
              height: { xs: 'calc(100vh - 150px)', sm: 'min(75vh, 760px)' },
              display: 'block',
              objectFit: 'contain',
            }}
          />
        )}
      </DialogContent>
      <DialogActions sx={{ p: 2 }}>
        <Button onClick={aoFechar} variant="contained">
          Fechar
        </Button>
      </DialogActions>
    </Dialog>
  )
}
