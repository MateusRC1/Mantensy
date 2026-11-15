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
import { Link as RouterLink } from 'react-router-dom'
import {
  consultarHistoricoAutorizado,
  validarCodigoAutorizacao,
} from '../api/autorizacoesOficina'
import HistoricoManutencoesEmpresa from '../components/empresa/HistoricoManutencoesEmpresa'
import RegistroEmpresaForm from '../components/empresa/RegistroEmpresaForm'
import { apresentarTipoCombustivel } from '../utils/formatadores'

const MENSAGEM_CODIGO_INVALIDO = 'Código de autorização inválido ou expirado.'

function mensagemErro(falha) {
  if (!falha.response) return 'Não foi possível validar o código de autorização.'
  if (falha.response.status === 403) return 'Você não possui permissão para validar códigos de autorização.'
  if ([400, 404, 409].includes(falha.response.status)) return MENSAGEM_CODIGO_INVALIDO
  if (falha.response.status !== 401) return 'Não foi possível validar o código de autorização.'
  return ''
}

export default function NovaManutencaoEmpresaPage() {
  const validandoRef = useRef(false)
  const consultaHistoricoIdRef = useRef(0)
  const [codigo, setCodigo] = useState('')
  const [veiculo, setVeiculo] = useState(null)
  const [historico, setHistorico] = useState([])
  const [carregandoHistorico, setCarregandoHistorico] = useState(false)
  const [erroHistorico, setErroHistorico] = useState(false)
  const [validando, setValidando] = useState(false)
  const [enviandoRegistro, setEnviandoRegistro] = useState(false)
  const [registroEnviado, setRegistroEnviado] = useState(false)
  const [erro, setErro] = useState('')

  function limparHistorico() {
    consultaHistoricoIdRef.current += 1
    setHistorico([])
    setCarregandoHistorico(false)
    setErroHistorico(false)
  }

  async function carregarHistorico(codigoAutorizacao) {
    const consultaId = consultaHistoricoIdRef.current + 1
    consultaHistoricoIdRef.current = consultaId
    setHistorico([])
    setCarregandoHistorico(true)
    setErroHistorico(false)

    try {
      const resposta = await consultarHistoricoAutorizado(codigoAutorizacao)
      if (consultaHistoricoIdRef.current !== consultaId) return
      setHistorico(Array.isArray(resposta.registros) ? resposta.registros : [])
    } catch {
      if (consultaHistoricoIdRef.current !== consultaId) return
      setErroHistorico(true)
    } finally {
      if (consultaHistoricoIdRef.current === consultaId) setCarregandoHistorico(false)
    }
  }

  async function localizarVeiculo(evento) {
    evento.preventDefault()
    if (validandoRef.current) return

    const codigoNormalizado = codigo.trim().toUpperCase()
    if (!codigoNormalizado) {
      setErro('Informe o código de autorização.')
      return
    }

    validandoRef.current = true
    limparHistorico()
    setVeiculo(null)
    setValidando(true)
    setErro('')

    try {
      const resposta = await validarCodigoAutorizacao(codigoNormalizado)
      setCodigo(codigoNormalizado)
      setVeiculo(resposta)
      carregarHistorico(codigoNormalizado)
    } catch (falha) {
      setVeiculo(null)
      setErro(mensagemErro(falha))
    } finally {
      validandoRef.current = false
      setValidando(false)
    }
  }

  function usarOutroCodigo() {
    if (enviandoRegistro) return
    validandoRef.current = false
    setCodigo('')
    setVeiculo(null)
    limparHistorico()
    setErro('')
    setValidando(false)
  }

  function tratarAutorizacaoInvalida(mensagem) {
    setCodigo('')
    setVeiculo(null)
    limparHistorico()
    setEnviandoRegistro(false)
    setErro(mensagem)
  }

  async function tratarRegistroEnviado() {
    setCodigo('')
    setVeiculo(null)
    limparHistorico()
    setErro('')
    setRegistroEnviado(true)
    setEnviandoRegistro(false)
  }

  function iniciarNovaManutencao() {
    setRegistroEnviado(false)
    setCodigo('')
    setVeiculo(null)
    limparHistorico()
    setErro('')
  }

  return (
    <Container component="main" maxWidth="lg" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Nova manutenção
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.75 }}>
            Informe o código de autorização fornecido pelo proprietário.
          </Typography>
        </Box>

        {registroEnviado && (
          <Paper variant="outlined" sx={{ p: { xs: 3, sm: 4 }, borderColor: 'success.main' }}>
            <Stack spacing={2.5} alignItems="flex-start">
              <Alert severity="success" sx={{ width: '100%' }}>
                Registro enviado ao proprietário para aprovação.
              </Alert>
              <Typography color="text.secondary">
                Acompanhe a resposta do proprietário na página de registros enviados.
              </Typography>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} sx={{ width: { xs: '100%', sm: 'auto' } }}>
                <Button component={RouterLink} to="/empresa/registros" variant="contained">
                  Ver registros enviados
                </Button>
                <Button variant="outlined" onClick={iniciarNovaManutencao}>
                  Nova manutenção
                </Button>
              </Stack>
            </Stack>
          </Paper>
        )}

        {!registroEnviado && !veiculo && (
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
                slotProps={{ htmlInput: { maxLength: 8, autoCapitalize: 'characters' } }}
                placeholder="K7M4P2XR"
                autoComplete="off"
                autoFocus
                required
                fullWidth
                disabled={validando}
              />
              <Button type="submit" variant="contained" size="large" disabled={validando}>
                {validando ? (
                  <CircularProgress size={22} color="inherit" aria-label="Validando código" />
                ) : (
                  'Localizar veículo'
                )}
              </Button>
            </Stack>
          </Paper>
        )}

        {!registroEnviado && veiculo && (
          <Stack spacing={3}>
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
                  <Typography color="text.secondary" sx={{ mt: 0.5 }}>
                    Combustível: {apresentarTipoCombustivel(veiculo.tipoCombustivel)}
                  </Typography>
                </Box>
                <Button variant="outlined" onClick={usarOutroCodigo} disabled={enviandoRegistro}>
                  Usar outro código
                </Button>
              </Stack>
            </Paper>

            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: { xs: 'minmax(0, 1fr)', md: 'minmax(0, 3fr) minmax(320px, 2fr)' },
                gap: 3,
                alignItems: 'start',
              }}
            >
              <RegistroEmpresaForm
                codigoAutorizacao={codigo}
                veiculo={veiculo}
                aoEnviar={tratarRegistroEnviado}
                aoInvalidarAutorizacao={tratarAutorizacaoInvalida}
                aoAlterarProcessamento={setEnviandoRegistro}
              />
              <HistoricoManutencoesEmpresa
                registros={historico}
                carregando={carregandoHistorico}
                erro={erroHistorico}
                aoTentarNovamente={() => carregarHistorico(codigo)}
              />
            </Box>
          </Stack>
        )}
      </Stack>
    </Container>
  )
}
