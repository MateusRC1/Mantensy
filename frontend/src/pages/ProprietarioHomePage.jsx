import { Container, Paper, Stack, Typography } from '@mui/material'
import { useAuth } from '../contexts/AuthContext'

export default function ProprietarioHomePage() {
  const { usuario } = useAuth()

  return (
    <Container component="main" maxWidth="lg" sx={{ py: { xs: 4, sm: 6 } }}>
      <Paper elevation={0} sx={{ p: { xs: 3, sm: 4 }, border: 1, borderColor: 'divider' }}>
        <Stack spacing={1}>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Bem-vindo ao Mantensy
          </Typography>
          <Typography color="text.secondary">
            Olá, {usuario.nome}. Esta é a estrutura inicial da sua área de proprietário.
          </Typography>
        </Stack>
      </Paper>
    </Container>
  )
}
