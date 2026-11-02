import { Box } from '@mui/material'
import { Outlet } from 'react-router-dom'
import CabecalhoAplicacao from '../components/CabecalhoAplicacao'

export default function ProprietarioLayout() {
  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
      <CabecalhoAplicacao perfil="Área do proprietário" />
      <Outlet />
    </Box>
  )
}
