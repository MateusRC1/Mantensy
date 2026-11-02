import { Box, CircularProgress } from '@mui/material'

export default function CarregamentoPagina() {
  return (
    <Box
      role="status"
      aria-label="Carregando aplicação"
      sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center' }}
    >
      <CircularProgress />
    </Box>
  )
}
