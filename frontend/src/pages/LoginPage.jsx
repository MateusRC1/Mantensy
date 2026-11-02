import { useState } from 'react'
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Container,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { useNavigate } from 'react-router-dom'
import logoMantensy from '../assets/brand/logo.png'
import { obterRotaInicial } from '../components/RotaProtegida'
import { useAuth } from '../contexts/AuthContext'

export default function LoginPage() {
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)
  const { login } = useAuth()
  const navigate = useNavigate()

  async function enviarFormulario(evento) {
    evento.preventDefault()
    setErro('')
    setEnviando(true)

    try {
      const usuario = await login(email, senha)
      navigate(obterRotaInicial(usuario.tipoUsuario), { replace: true })
    } catch (falha) {
      if (!falha.response) {
        setErro('Não foi possível conectar ao servidor.')
      } else if (falha.response.status === 401) {
        setErro('E-mail ou senha inválidos.')
      } else {
        setErro('Não foi possível entrar. Tente novamente.')
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Box
      component="main"
      sx={{
        minHeight: '100vh',
        display: 'grid',
        placeItems: 'center',
        py: { xs: 3, sm: 6 },
        background: 'linear-gradient(145deg, #f7f9fc 0%, #e9f0ff 100%)',
      }}
    >
      <Container maxWidth="sm">
        <Paper elevation={0} sx={{ p: { xs: 3, sm: 5 }, border: 1, borderColor: 'divider' }}>
          <Stack spacing={3.5}>
            <Box
              sx={{
                position: 'relative',
                width: '100%',
                maxWidth: 390,
                height: { xs: 90, sm: 108 },
                mx: 'auto',
                overflow: 'hidden',
              }}
            >
              <Box
                component="img"
                src={logoMantensy}
                alt="Mantensy — Gestão de Manutenção Veicular"
                sx={{ position: 'absolute', top: '50%', width: '100%', transform: 'translateY(-50%)' }}
              />
            </Box>

            <Box textAlign="center">
              <Typography component="h1" variant="h4" fontWeight={800} gutterBottom>
                Acesse sua conta
              </Typography>
              <Typography color="text.secondary">
                Entre para acessar o Mantensy.
              </Typography>
            </Box>

            <Box component="form" onSubmit={enviarFormulario}>
              <Stack spacing={2.5}>
                {erro && <Alert severity="error">{erro}</Alert>}

                <TextField
                  label="E-mail"
                  type="email"
                  value={email}
                  onChange={(evento) => setEmail(evento.target.value)}
                  autoComplete="email"
                  autoFocus
                  required
                  fullWidth
                  disabled={enviando}
                />
                <TextField
                  label="Senha"
                  type="password"
                  value={senha}
                  onChange={(evento) => setSenha(evento.target.value)}
                  autoComplete="current-password"
                  required
                  fullWidth
                  disabled={enviando}
                />
                <Button type="submit" variant="contained" size="large" disabled={enviando}>
                  {enviando ? <CircularProgress size={24} color="inherit" aria-label="Entrando" /> : 'Entrar'}
                </Button>
              </Stack>
            </Box>
          </Stack>
        </Paper>
      </Container>
    </Box>
  )
}
