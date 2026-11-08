import { Button, Container, Paper, Stack, Typography } from '@mui/material'
import { Link as RouterLink } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'

export default function EmpresaHomePage() {
  const { usuario } = useAuth()

  return (
    <Container component="main" maxWidth="lg" sx={{ py: { xs: 4, sm: 6 } }}>
      <Paper elevation={0} sx={{ p: { xs: 3, sm: 4 }, border: 1, borderColor: 'divider' }}>
        <Stack spacing={2} alignItems="flex-start">
          <Typography component="h1" variant="h4" fontWeight={800}>
            Bem-vindo ao Mantensy
          </Typography>
          <Typography color="text.secondary">
            Olá, {usuario.nome}. Acompanhe os registros enviados aos proprietários.
          </Typography>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5}>
            <Button component={RouterLink} to="/empresa/registros" variant="contained">
              Registros enviados
            </Button>
            <Button component={RouterLink} to="/empresa/nova-manutencao" variant="outlined">
              Nova manutenção
            </Button>
          </Stack>
        </Stack>
      </Paper>
    </Container>
  )
}
