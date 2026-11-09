import { useEffect, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Container,
  FormControl,
  InputLabel,
  MenuItem,
  Paper,
  Select,
  Skeleton,
  Stack,
  Typography,
} from '@mui/material'
import { useSearchParams } from 'react-router-dom'
import { listarRegistrosEnviados } from '../api/registros'
import RegistroEnviadoCard from '../components/empresa/RegistroEnviadoCard'
import RegistroEnviadoDetalhesDialog from '../components/empresa/RegistroEnviadoDetalhesDialog'

const FILTROS = [
  { valor: '', rotulo: 'Todos' },
  { valor: 'PENDENTE_APROVACAO', rotulo: 'Pendentes' },
  { valor: 'APROVADO', rotulo: 'Aprovados' },
  { valor: 'RECUSADO', rotulo: 'Recusados' },
]

const MENSAGENS_VAZIAS = {
  PENDENTE_APROVACAO: 'Nenhum registro pendente encontrado.',
  APROVADO: 'Nenhum registro aprovado encontrado.',
  RECUSADO: 'Nenhum registro recusado encontrado.',
}

const STATUS_VALIDOS = new Set(['PENDENTE_APROVACAO', 'APROVADO', 'RECUSADO'])

function ListaCarregando() {
  return (
    <Box
      aria-label="Carregando registros enviados"
      sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' }, gap: 3 }}
    >
      {[1, 2, 3, 4].map((item) => (
        <Paper key={item} variant="outlined" sx={{ p: 3 }}>
          <Stack spacing={1.5}>
            <Skeleton variant="text" width="55%" height={34} />
            <Skeleton variant="rounded" width={145} height={26} />
            <Skeleton variant="text" width="70%" />
            <Skeleton variant="text" width="45%" height={38} />
            <Skeleton variant="rounded" height={42} />
          </Stack>
        </Paper>
      ))}
    </Box>
  )
}

function mensagemErroListagem(falha) {
  if (falha.response?.status === 403) {
    return 'Você não possui permissão para acessar os registros desta empresa.'
  }

  if (falha.response?.status === 401) return ''

  return 'Não foi possível carregar os registros enviados.'
}

export default function RegistrosEnviadosEmpresaPage() {
  const [parametrosBusca, setParametrosBusca] = useSearchParams()
  const [tentativa, setTentativa] = useState(0)
  const [registros, setRegistros] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')
  const [registroSelecionado, setRegistroSelecionado] = useState(null)
  const statusInformado = parametrosBusca.get('status')
  const status = STATUS_VALIDOS.has(statusInformado) ? statusInformado : ''

  useEffect(() => {
    if (!statusInformado || STATUS_VALIDOS.has(statusInformado)) return

    const parametrosNormalizados = new URLSearchParams(parametrosBusca)
    parametrosNormalizados.delete('status')
    setParametrosBusca(parametrosNormalizados, { replace: true })
  }, [parametrosBusca, setParametrosBusca, statusInformado])

  useEffect(() => {
    let ativo = true

    async function carregarRegistros() {
      setCarregando(true)
      setRegistros([])
      setErro('')

      try {
        const resposta = await listarRegistrosEnviados(status || undefined)
        if (ativo) setRegistros(Array.isArray(resposta) ? resposta : [])
      } catch (falha) {
        if (ativo) setErro(mensagemErroListagem(falha))
      } finally {
        if (ativo) setCarregando(false)
      }
    }

    carregarRegistros()

    return () => {
      ativo = false
    }
  }, [status, tentativa])

  const mensagemVazia = status
    ? MENSAGENS_VAZIAS[status]
    : 'Você ainda não enviou registros de manutenção.'

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={4}>
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          justifyContent="space-between"
          alignItems={{ xs: 'stretch', sm: 'flex-end' }}
          spacing={2}
        >
          <Box>
            <Typography component="h1" variant="h4" fontWeight={800}>
              Registros enviados
            </Typography>
            <Typography color="text.secondary" sx={{ mt: 0.5 }}>
              Acompanhe os registros enviados aos proprietários e o status de cada solicitação.
            </Typography>
          </Box>

          <FormControl size="small" sx={{ minWidth: { sm: 200 } }}>
            <InputLabel id="filtro-status-registros">Status</InputLabel>
            <Select
              labelId="filtro-status-registros"
              value={status}
              label="Status"
              onChange={(evento) => {
                setRegistroSelecionado(null)
                const novoStatus = evento.target.value
                const novosParametros = new URLSearchParams(parametrosBusca)

                if (novoStatus) {
                  novosParametros.set('status', novoStatus)
                } else {
                  novosParametros.delete('status')
                }

                setParametrosBusca(novosParametros)
              }}
            >
              {FILTROS.map((filtro) => (
                <MenuItem key={filtro.valor || 'todos'} value={filtro.valor}>
                  {filtro.rotulo}
                </MenuItem>
              ))}
            </Select>
          </FormControl>
        </Stack>

        {carregando && <ListaCarregando />}

        {!carregando && erro && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={() => setTentativa((atual) => atual + 1)}>
                Tentar novamente
              </Button>
            }
          >
            {erro}
          </Alert>
        )}

        {!carregando && !erro && registros.length === 0 && (
          <Paper variant="outlined" sx={{ py: { xs: 5, sm: 7 }, px: 3, textAlign: 'center' }}>
            <Typography variant="h6" fontWeight={800}>
              {mensagemVazia}
            </Typography>
          </Paper>
        )}

        {!carregando && !erro && registros.length > 0 && (
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
              gap: 3,
            }}
          >
            {registros.map((registro) => (
              <RegistroEnviadoCard
                key={registro.id}
                registro={registro}
                aoVerDetalhes={setRegistroSelecionado}
              />
            ))}
          </Box>
        )}
      </Stack>

      <RegistroEnviadoDetalhesDialog
        registro={registroSelecionado}
        aberto={Boolean(registroSelecionado)}
        aoFechar={() => setRegistroSelecionado(null)}
      />
    </Container>
  )
}
