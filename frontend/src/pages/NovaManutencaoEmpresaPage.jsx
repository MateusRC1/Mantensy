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
} from '@mui/material'
import { validarCodigoAutorizacao } from '../api/autorizacoesOficina'

const MENSAGEM_CODIGO_INVALIDO = 'Código de autorização inválido ou expirado.'

function mensagemErro(falha) {
  if (!falha.response) return 'Não foi possível validar o código de autorização.'
  if (falha.response.status === 403) return 'Você não possui permissão para validar códigos de autorização.'
  if ([400, 404, 409].includes(falha.response.status)) return MENSAGEM_CODIGO_INVALIDO
  if (falha.response.status !== 401) return 'Não foi possível validar o código de autorização.'
  return ''
}

export default function NovaManutencaoEmpresaPage() {
  const enviandoRef = useRef(false)
  const [codigo, setCodigo] = useState('')
  const [veiculo, setVeiculo] = useState(null)
  const [validando, setValidando] = useState(false)
  const [erro, setErro] = useState('')

  async function localizarVeiculo(evento) {
    evento.preventDefault()
    if (enviandoRef.current) return

    const codigoNormalizado = codigo.trim().toUpperCase()
    if (!codigoNormalizado) {
      setErro('Informe o código de autorização.')
      return
    }

    enviandoRef.current = true
    setValidando(true)
    setErro('')

    try {
      const resposta = await validarCodigoAutorizacao(codigoNormalizado)
      setCodigo(codigoNormalizado)
      setVeiculo(resposta)
    } catch (falha) {
      setVeiculo(null)
      setErro(mensagemErro(falha))
    } finally {
      enviandoRef.current = false
      setValidando(false)
    }
  }

  function usarOutroCodigo() {
    enviandoRef.current = false
    setCodigo('')
    setVeiculo(null)
    setErro('')
    setValidando(false)
  }

  return (
    <Container component="main" maxWidth="md" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Nova manutenção
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.75 }}>
            Informe o código de autorização fornecido pelo proprietário.
          </Typography>
        </Box>

        {!veiculo && (
          <Paper component="form" onSubmit={localizarVeiculo} variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
            <Stack spacing={2.5}>
              {erro && <Alert severity="error">{erro}</Alert>}
              <TextField
                label="Código de autorização"
                value={codigo}
                onChange={(evento) => {
                  setCodigo(evento.target.value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 8))
                  setErro('')
                }}
                inputProps={{ maxLength: 8, autoCapitalize: 'characters' }}
                placeholder="K7M4P2XR"
                autoComplete="off"
                autoFocus
                fullWidth
                disabled={validando}
              />
              <Button type="submit" variant="contained" size="large" disabled={validando}>
                {validando ? <CircularProgress size={22} color="inherit" /> : 'Localizar veículo'}
              </Button>
            </Stack>
          </Paper>
        )}

        {veiculo && (
          <Paper variant="outlined" sx={{ p: { xs: 3, sm: 4 }, borderColor: 'success.main' }}>
            <Stack spacing={2.5} alignItems="flex-start">
              <Alert severity="success" sx={{ width: '100%' }}>
                Veículo autorizado
              </Alert>
              <Box>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  {veiculo.marca} {veiculo.modelo}
                </Typography>
                <Typography color="primary.main" fontWeight={800} sx={{ mt: 0.5 }}>
                  {veiculo.placa}
                </Typography>
                {veiculo.ano != null && (
                  <Typography color="text.secondary" sx={{ mt: 0.5 }}>
                    Ano {veiculo.ano}
                  </Typography>
                )}
              </Box>
              <Typography color="text.secondary">
                Veículo autorizado. O registro da manutenção será realizado na próxima etapa.
              </Typography>
              <Button variant="outlined" onClick={usarOutroCodigo}>
                Usar outro código
              </Button>
            </Stack>
          </Paper>
        )}
      </Stack>
    </Container>
  )
}
