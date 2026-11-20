import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Container,
  Paper,
  Stack,
  Typography,
} from '@mui/material'
import { useNavigate } from 'react-router-dom'
import { confirmarEmail } from '../api/auth'
import logoMantensy from '../assets/brand/logo.png'

const ESTADOS = {
  CONFIRMANDO: 'CONFIRMANDO',
  SUCESSO: 'SUCESSO',
  ERRO: 'ERRO',
}

export default function ConfirmarEmailPage() {
  const [token] = useState(() => new URLSearchParams(window.location.search).get('token'))
  const [estado, setEstado] = useState(ESTADOS.CONFIRMANDO)
  const [mensagemErro, setMensagemErro] = useState('Este link de confirmação é inválido ou expirou.')
  const confirmacaoRef = useRef(null)
  const navigate = useNavigate()

  useEffect(() => {
    window.history.replaceState(window.history.state, '', window.location.pathname)

    if (!token) {
      setEstado(ESTADOS.ERRO)
      return undefined
    }

    let ativo = true
    confirmacaoRef.current ??= confirmarEmail(token)
    confirmacaoRef.current
      .then(() => {
        if (ativo) setEstado(ESTADOS.SUCESSO)
      })
      .catch((falha) => {
        if (ativo) {
          if (falha.response?.data?.codigo === 'EMAIL_NAO_DISPONIVEL') {
            setMensagemErro('Este endereço de e-mail não está mais disponível.')
          }
          setEstado(ESTADOS.ERRO)
        }
      })

    return () => {
      ativo = false
    }
  }, [token])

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
          <Stack spacing={3} alignItems="center" textAlign="center">
            <Box component="img" src={logoMantensy} alt="Mantensy" sx={{ width: '100%', maxWidth: 320 }} />

            {estado === ESTADOS.CONFIRMANDO && (
              <>
                <CircularProgress aria-label="Confirmando e-mail" />
                <Typography component="h1" variant="h5" fontWeight={800}>
                  Confirmando seu e-mail...
                </Typography>
              </>
            )}

            {estado === ESTADOS.SUCESSO && (
              <>
                <Alert severity="success" sx={{ width: '100%' }}>
                  E-mail confirmado com sucesso. Você já pode entrar no Mantensy.
                </Alert>
                <Button variant="contained" size="large" onClick={() => navigate('/login', { replace: true })}>
                  Entrar
                </Button>
              </>
            )}

            {estado === ESTADOS.ERRO && (
              <>
                <Alert severity="error" sx={{ width: '100%' }}>
                  {mensagemErro}
                </Alert>
                <Button variant="outlined" size="large" onClick={() => navigate('/login', { replace: true })}>
                  Voltar para o login
                </Button>
              </>
            )}
          </Stack>
        </Paper>
      </Container>
    </Box>
  )
}
