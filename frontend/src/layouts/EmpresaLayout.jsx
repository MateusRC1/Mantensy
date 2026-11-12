import { useState } from 'react'
import {
  AppBar,
  Avatar,
  Box,
  Button,
  Divider,
  Drawer,
  IconButton,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Stack,
  SvgIcon,
  Toolbar,
  Typography,
} from '@mui/material'
import { NavLink, Outlet } from 'react-router-dom'
import iconeMantensy from '../assets/brand/icone.png'
import { useAuth } from '../contexts/AuthContext'

const LARGURA_MENU = 264

function IconeMenu() {
  return (
    <SvgIcon>
      <path d="M3 6h18v2H3V6Zm0 5h18v2H3v-2Zm0 5h18v2H3v-2Z" />
    </SvgIcon>
  )
}

function IconeInicio() {
  return (
    <SvgIcon>
      <path d="m12 3-9 8h3v9h5v-6h2v6h5v-9h3l-9-8Z" />
    </SvgIcon>
  )
}

function IconePerfil() {
  return (
    <SvgIcon>
      <path d="M12 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10Zm0 2c-5 0-9 2.5-9 5.5V22h18v-2.5C21 16.5 17 14 12 14Z" />
    </SvgIcon>
  )
}

function IconeRegistros() {
  return (
    <SvgIcon>
      <path d="M19 3h-4.2A3 3 0 0 0 9.2 3H5a2 2 0 0 0-2 2v15a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2Zm-7-1a1 1 0 1 1 0 2 1 1 0 0 1 0-2Zm5 16H7v-2h10v2Zm0-4H7v-2h10v2Zm0-4H7V8h10v2Z" />
    </SvgIcon>
  )
}

function IconeNovaManutencao() {
  return (
    <SvgIcon>
      <path d="M19.4 13a7.5 7.5 0 0 1-9.4 9.4l4.3-4.3-2.4-2.4-4.3 4.3A7.5 7.5 0 0 1 17 10.6l-3.5 3.5 2.4 2.4 3.5-3.5ZM5 3h2v3h3v2H7v3H5V8H2V6h3V3Z" />
    </SvgIcon>
  )
}

function IconeSair() {
  return (
    <SvgIcon>
      <path d="M10 17v-2h4V9h-4V7h6v10h-6Zm-1-1-5-4 5-4v3h4v2H9v3Z" />
    </SvgIcon>
  )
}

export default function EmpresaLayout() {
  const [menuAberto, setMenuAberto] = useState(false)
  const { usuario, logout } = useAuth()

  function fecharMenu() {
    setMenuAberto(false)
  }

  const conteudoMenu = (
    <Stack sx={{ height: '100%' }}>
      <Stack direction="row" alignItems="center" spacing={1.25} sx={{ minHeight: 73, px: 2.5 }}>
        <Avatar src={iconeMantensy} alt="Ícone Mantensy" variant="rounded" sx={{ width: 42, height: 42 }} />
        <Box sx={{ minWidth: 0 }}>
          <Typography variant="h6" fontWeight={800} lineHeight={1.1}>
            Mantensy
          </Typography>
          <Typography variant="caption" color="text.secondary">
            Área da empresa
          </Typography>
        </Box>
      </Stack>

      <Divider />

      <List component="nav" aria-label="Navegação da empresa" sx={{ px: 1.5, py: 2 }}>
        <ListItemButton
          component={NavLink}
          to="/empresa"
          end
          onClick={fecharMenu}
          sx={{ mb: 0.5, '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconeInicio />
          </ListItemIcon>
          <ListItemText primary="Início" />
        </ListItemButton>

        <ListItemButton
          component={NavLink}
          to="/empresa/perfil"
          onClick={fecharMenu}
          sx={{ mb: 0.5, '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconePerfil />
          </ListItemIcon>
          <ListItemText primary="Meu perfil" />
        </ListItemButton>

        <ListItemButton
          component={NavLink}
          to="/empresa/registros"
          onClick={fecharMenu}
          sx={{ mb: 0.5, '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconeRegistros />
          </ListItemIcon>
          <ListItemText primary="Registros enviados" />
        </ListItemButton>

        <ListItemButton
          component={NavLink}
          to="/empresa/nova-manutencao"
          onClick={fecharMenu}
          sx={{ '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconeNovaManutencao />
          </ListItemIcon>
          <ListItemText primary="Nova manutenção" />
        </ListItemButton>
      </List>

      <Box sx={{ mt: 'auto', p: 2 }}>
        <Box sx={{ px: 1, pb: 1.5 }}>
          <Typography variant="body2" fontWeight={700} noWrap>
            {usuario.nome}
          </Typography>
          <Typography variant="caption" color="text.secondary" noWrap display="block">
            {usuario.email}
          </Typography>
        </Box>
        <Button fullWidth variant="outlined" color="inherit" startIcon={<IconeSair />} onClick={logout}>
          Sair
        </Button>
      </Box>
    </Stack>
  )

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', bgcolor: 'background.default' }}>
      <AppBar
        position="fixed"
        color="inherit"
        elevation={0}
        sx={{ display: { md: 'none' }, borderBottom: 1, borderColor: 'divider' }}
      >
        <Toolbar>
          <IconButton
            edge="start"
            color="inherit"
            aria-label="Abrir menu"
            onClick={() => setMenuAberto(true)}
            sx={{ mr: 1 }}
          >
            <IconeMenu />
          </IconButton>
          <Avatar src={iconeMantensy} alt="" variant="rounded" sx={{ width: 34, height: 34, mr: 1 }} />
          <Typography variant="h6" fontWeight={800}>
            Mantensy
          </Typography>
        </Toolbar>
      </AppBar>

      <Drawer
        variant="temporary"
        open={menuAberto}
        onClose={fecharMenu}
        ModalProps={{ keepMounted: true }}
        sx={{
          display: { xs: 'block', md: 'none' },
          '& .MuiDrawer-paper': { width: LARGURA_MENU, boxSizing: 'border-box' },
        }}
      >
        {conteudoMenu}
      </Drawer>

      <Drawer
        variant="permanent"
        sx={{
          display: { xs: 'none', md: 'block' },
          width: LARGURA_MENU,
          flexShrink: 0,
          '& .MuiDrawer-paper': { width: LARGURA_MENU, boxSizing: 'border-box' },
        }}
        open
      >
        {conteudoMenu}
      </Drawer>

      <Box component="main" sx={{ flexGrow: 1, minWidth: 0 }}>
        <Toolbar sx={{ display: { md: 'none' } }} />
        <Outlet />
      </Box>
    </Box>
  )
}
