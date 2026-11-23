import { useRef, useState } from 'react'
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
  Link as MuiLink,
} from '@mui/material'
import { Link as RouterLink, useLocation, useNavigate } from 'react-router-dom'
import { reenviarConfirmacao } from '../api/auth'
import logoMantensy from '../assets/brand/logo.png'
import { obterRotaInicial } from '../components/RotaProtegida'
import { useAuth } from '../contexts/AuthContext'

export default function LoginPage() {
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [emailNaoVerificado, setEmailNaoVerificado] = useState(false)
  const [reenviando, setReenviando] = useState(false)
  const [mensagemReenvio, setMensagemReenvio] = useState('')
  const reenviandoRef = useRef(false)
  const { login } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [mensagemCadastro, setMensagemCadastro] = useState(() => location.state?.mensagemCadastro || '')

  async function enviarFormulario(evento) {
    evento.preventDefault()
    setErro('')
    setMensagemCadastro('')
    setMensagemReenvio('')
    setEmailNaoVerificado(false)
    setEnviando(true)

    try {
      const usuario = await login(email, senha)
      navigate(obterRotaInicial(usuario.tipoUsuario), { replace: true })
    } catch (falha) {
      if (!falha.response) {
        setErro('Não foi possível conectar ao servidor.')
      } else if (
        falha.response.status === 403
        && falha.response.data?.codigo === 'EMAIL_NAO_VERIFICADO'
      ) {
        setErro('Seu e-mail ainda não foi confirmado.')
        setEmailNaoVerificado(true)
      } else if (falha.response.status === 401) {
        setErro('E-mail ou senha inválidos.')
      } else {
        setErro('Não foi possível entrar. Tente novamente.')
      }
    } finally {
      setEnviando(false)
    }
  }

  async function solicitarReenvio() {
    if (reenviandoRef.current) return

    reenviandoRef.current = true
    setReenviando(true)
    setErro('')
    setMensagemReenvio('')
    try {
      await reenviarConfirmacao(email)
      setMensagemReenvio(
        'Se houver uma conta pendente de confirmação para este e-mail, enviaremos uma nova mensagem.',
      )
    } catch {
      setErro('Não foi possível solicitar o reenvio. Tente novamente.')
    } finally {
      reenviandoRef.current = false
      setReenviando(false)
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
                width: '100%',
                height: { xs: 90, sm: 108 },
                display: 'flex',
                justifyContent: 'center',
                alignItems: 'center',
                overflow: 'hidden',
              }}
            >
              <Box
                component="img"
                src={logoMantensy}
                alt="Mantensy — Gestão de Manutenção Veicular"
                sx={{ width: '100%', maxWidth: 390, height: 'auto', display: 'block', flexShrink: 0 }}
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
                {mensagemCadastro && <Alert severity="success">{mensagemCadastro}</Alert>}
                {mensagemReenvio && <Alert severity="success">{mensagemReenvio}</Alert>}
                {erro && <Alert severity="error">{erro}</Alert>}

                {emailNaoVerificado && (
                  <Button
                    type="button"
                    variant="outlined"
                    onClick={solicitarReenvio}
                    disabled={reenviando || enviando}
                  >
                    {reenviando ? (
                      <CircularProgress size={22} color="inherit" aria-label="Reenviando confirmação" />
                    ) : (
                      'Reenviar e-mail de confirmação'
                    )}
                  </Button>
                )}

                <TextField
                  label="E-mail"
                  type="email"
                  value={email}
                  onChange={(evento) => setEmail(evento.target.value)}
                  autoComplete="email"
                  autoFocus
                  required
                  fullWidth
                  disabled={enviando || reenviando}
                />
                <TextField
                  label="Senha"
                  type="password"
                  value={senha}
                  onChange={(evento) => setSenha(evento.target.value)}
                  autoComplete="current-password"
                  required
                  fullWidth
                  disabled={enviando || reenviando}
                />
                <Button type="submit" variant="contained" size="large" disabled={enviando || reenviando}>
                  {enviando ? <CircularProgress size={24} color="inherit" aria-label="Entrando" /> : 'Entrar'}
                </Button>
              </Stack>
            </Box>

            <Typography textAlign="center" color="text.secondary">
              Ainda não possui uma conta?{' '}
              <MuiLink component={RouterLink} to="/cadastro" fontWeight={700} underline="hover">
                Criar conta
              </MuiLink>
            </Typography>
          </Stack>
        </Paper>
      </Container>
    </Box>
  )
}
