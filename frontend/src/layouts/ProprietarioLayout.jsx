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

function IconeVeiculo() {
  return (
    <SvgIcon>
      <path d="M18.92 6.01A1.5 1.5 0 0 0 17.5 5h-11a1.5 1.5 0 0 0-1.42 1.01L3 12v8h2v-2h14v2h2v-8l-2.08-5.99ZM6.5 7h11l1.38 4H5.12L6.5 7ZM6.5 16A1.5 1.5 0 1 1 6.5 13a1.5 1.5 0 0 1 0 3Zm11 0a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3Z" />
    </SvgIcon>
  )
}

function IconeSolicitacoes() {
  return (
    <SvgIcon>
      <path d="M19 3h-4.2A3 3 0 0 0 9.2 3H5a2 2 0 0 0-2 2v15a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2Zm-7-1a1 1 0 1 1 0 2 1 1 0 0 1 0-2Zm-2 15-4-4 1.4-1.4 2.6 2.6 6.6-6.6L18 9l-8 8Z" />
    </SvgIcon>
  )
}

function IconeAlertas() {
  return (
    <SvgIcon>
      <path d="M12 22a2.5 2.5 0 0 0 2.45-2h-4.9A2.5 2.5 0 0 0 12 22Zm6-6v-5a6 6 0 0 0-5-5.91V4a1 1 0 1 0-2 0v1.09A6 6 0 0 0 6 11v5l-2 2v1h16v-1l-2-2Z" />
    </SvgIcon>
  )
}

function IconeIndicadores() {
  return (
    <SvgIcon>
      <path d="M4 19h16v2H2V3h2v16Zm3-2H5v-6h2v6Zm4 0H9V7h2v10Zm4 0h-2V9h2v8Zm4 0h-2V5h2v12Z" />
    </SvgIcon>
  )
}

function IconeTransferencias() {
  return (
    <SvgIcon>
      <path d="M7 7h10V4l5 4-5 4V9H7V7Zm10 8H7v-3l-5 4 5 4v-3h10v-2Z" />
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

export default function ProprietarioLayout() {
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
            Área do proprietário
          </Typography>
        </Box>
      </Stack>

      <Divider />

      <List component="nav" aria-label="Navegação do proprietário" sx={{ px: 1.5, py: 2 }}>
        <ListItemButton
          component={NavLink}
          to="/proprietario"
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
          to="/proprietario/perfil"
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
          to="/proprietario/veiculos"
          onClick={fecharMenu}
          sx={{ '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconeVeiculo />
          </ListItemIcon>
          <ListItemText primary="Meus Veículos" />
        </ListItemButton>

        <ListItemButton
          component={NavLink}
          to="/proprietario/alertas"
          onClick={fecharMenu}
          sx={{ mt: 0.5, '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconeAlertas />
          </ListItemIcon>
          <ListItemText primary="Alertas" />
        </ListItemButton>

        <ListItemButton
          component={NavLink}
          to="/proprietario/solicitacoes"
          onClick={fecharMenu}
          sx={{ mt: 0.5, '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconeSolicitacoes />
          </ListItemIcon>
          <ListItemText primary="Solicitações" />
        </ListItemButton>

        <ListItemButton
          component={NavLink}
          to="/proprietario/transferencias"
          onClick={fecharMenu}
          sx={{ mt: 0.5, '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconeTransferencias />
          </ListItemIcon>
          <ListItemText primary="Transferências" />
        </ListItemButton>

        <ListItemButton
          component={NavLink}
          to="/proprietario/indicadores"
          onClick={fecharMenu}
          sx={{ mt: 0.5, '&.active': { bgcolor: 'primary.main', color: 'primary.contrastText' } }}
        >
          <ListItemIcon sx={{ minWidth: 40, color: 'inherit' }}>
            <IconeIndicadores />
          </ListItemIcon>
          <ListItemText primary="Indicadores" />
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
