import { AppBar, Avatar, Box, Button, Container, Stack, Toolbar, Typography } from '@mui/material'
import { useAuth } from '../contexts/AuthContext'
import iconeMantensy from '../assets/brand/icone.png'

export default function CabecalhoAplicacao({ perfil }) {
  const { usuario, logout } = useAuth()

  return (
    <AppBar position="static" color="inherit" elevation={0} sx={{ borderBottom: 1, borderColor: 'divider' }}>
      <Container maxWidth="lg">
        <Toolbar disableGutters sx={{ minHeight: { xs: 64, sm: 72 } }}>
          <Stack direction="row" alignItems="center" spacing={1.25} sx={{ flexGrow: 1, minWidth: 0 }}>
            <Avatar src={iconeMantensy} alt="Ícone Mantensy" variant="rounded" sx={{ width: 42, height: 42 }} />
            <Box sx={{ minWidth: 0 }}>
              <Typography variant="h6" component="div" fontWeight={800} lineHeight={1.1}>
                Mantensy
              </Typography>
              <Typography variant="caption" color="text.secondary">
                {perfil}
              </Typography>
            </Box>
          </Stack>

          <Stack direction="row" alignItems="center" spacing={{ xs: 1, sm: 2 }}>
            <Typography
              variant="body2"
              fontWeight={600}
              sx={{ display: { xs: 'none', sm: 'block' }, maxWidth: 220 }}
              noWrap
            >
              {usuario.nome}
            </Typography>
            <Button variant="outlined" onClick={logout}>
              Sair
            </Button>
          </Stack>
        </Toolbar>
      </Container>
    </AppBar>
  )
}
