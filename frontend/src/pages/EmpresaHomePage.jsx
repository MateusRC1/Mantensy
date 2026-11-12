import { useEffect, useMemo, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Container,
  Grid,
  Paper,
  Skeleton,
  Stack,
  Typography,
} from '@mui/material'
import { Link as RouterLink } from 'react-router-dom'
import { consultarMinhaEmpresa } from '../api/empresas'
import { listarRegistrosEnviados } from '../api/registros'
import DashboardResumoCard from '../components/dashboard/DashboardResumoCard'
import GraficoRegistrosMensais from '../components/empresa/GraficoRegistrosMensais'
import GraficoRegistrosPorStatus from '../components/empresa/GraficoRegistrosPorStatus'
import RegistroEnviadoDetalhesDialog from '../components/empresa/RegistroEnviadoDetalhesDialog'
import RegistroRecenteEmpresa from '../components/empresa/RegistroRecenteEmpresa'
import { useAuth } from '../contexts/AuthContext'
import {
  calcularResumoRegistrosEmpresa,
  construirRegistrosMensaisEmpresa,
  obterAtividadeRecenteEmpresa,
} from '../utils/dashboardEmpresa'

function AtividadeCarregando() {
  return (
    <Stack spacing={1.5} aria-label="Carregando atividade recente">
      {[1, 2, 3].map((item) => (
        <Paper key={item} variant="outlined" sx={{ p: 2.25 }}>
          <Stack direction="row" justifyContent="space-between" spacing={2}>
            <Box sx={{ flexGrow: 1 }}>
              <Skeleton width="30%" height={28} />
              <Skeleton width="55%" />
              <Skeleton width="25%" />
            </Box>
            <Skeleton variant="rounded" width={105} height={32} />
          </Stack>
        </Paper>
      ))}
    </Stack>
  )
}

function GraficoCarregando() {
  return <Skeleton variant="rounded" height={300} />
}

export default function EmpresaHomePage() {
  const { usuario } = useAuth()
  const [empresa, setEmpresa] = useState(null)
  const [registros, setRegistros] = useState([])
  const [registroSelecionado, setRegistroSelecionado] = useState(null)
  const [carregandoEmpresa, setCarregandoEmpresa] = useState(true)
  const [carregandoRegistros, setCarregandoRegistros] = useState(true)
  const [erroEmpresa, setErroEmpresa] = useState(false)
  const [erroRegistros, setErroRegistros] = useState(false)
  const [tentativaRegistros, setTentativaRegistros] = useState(0)

  useEffect(() => {
    let ativo = true

    async function carregarEmpresa() {
      setCarregandoEmpresa(true)
      setErroEmpresa(false)
      try {
        const resposta = await consultarMinhaEmpresa()
        if (ativo) setEmpresa(resposta)
      } catch (falha) {
        if (ativo && falha.response?.status !== 401) setErroEmpresa(true)
        if (ativo) setEmpresa(null)
      } finally {
        if (ativo) setCarregandoEmpresa(false)
      }
    }

    carregarEmpresa()
    return () => {
      ativo = false
    }
  }, [])

  useEffect(() => {
    let ativo = true

    async function carregarRegistros() {
      setCarregandoRegistros(true)
      setErroRegistros(false)
      try {
        const resposta = await listarRegistrosEnviados()
        if (ativo) setRegistros(Array.isArray(resposta) ? resposta : [])
      } catch (falha) {
        if (ativo && falha.response?.status !== 401) setErroRegistros(true)
        if (ativo) setRegistros([])
      } finally {
        if (ativo) setCarregandoRegistros(false)
      }
    }

    carregarRegistros()
    return () => {
      ativo = false
    }
  }, [tentativaRegistros])

  const resumo = useMemo(() => calcularResumoRegistrosEmpresa(registros), [registros])
  const atividadeRecente = useMemo(() => obterAtividadeRecenteEmpresa(registros), [registros])
  const registrosMensais = useMemo(() => construirRegistrosMensaisEmpresa(registros), [registros])
  const nomeEmpresa =
    empresa?.nomeFantasia?.trim() || empresa?.razaoSocial?.trim() || usuario?.nome || 'empresa'

  return (
    <Container component="main" maxWidth="xl" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          {carregandoEmpresa ? (
            <Skeleton height={52} sx={{ width: { xs: '80%', sm: 430 } }} />
          ) : (
            <Typography component="h1" variant="h4" fontWeight={800}>
              Olá, {nomeEmpresa}
            </Typography>
          )}
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Acompanhe os registros enviados aos seus clientes.
          </Typography>
        </Box>

        {erroEmpresa && (
          <Alert severity="warning">
            Os dados cadastrais da empresa não estão disponíveis. A identificação da conta será utilizada.
          </Alert>
        )}

        {erroRegistros && (
          <Alert
            severity="error"
            action={
              <Button
                color="inherit"
                size="small"
                onClick={() => setTentativaRegistros((atual) => atual + 1)}
              >
                Tentar novamente
              </Button>
            }
          >
            Não foi possível carregar os dados do Dashboard.
          </Alert>
        )}

        <Grid container spacing={2.5}>
          <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
            <DashboardResumoCard
              titulo="Registros enviados"
              valor={resumo.total}
              carregando={carregandoRegistros}
              erro={erroRegistros}
              textoAcao="Ver registros"
              destino="/empresa/registros"
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
            <DashboardResumoCard
              titulo="Aguardando aprovação"
              valor={resumo.pendentes}
              carregando={carregandoRegistros}
              erro={erroRegistros}
              textoAcao="Ver pendentes"
              destino="/empresa/registros?status=PENDENTE_APROVACAO"
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
            <DashboardResumoCard
              titulo="Aprovados"
              valor={resumo.aprovados}
              carregando={carregandoRegistros}
              erro={erroRegistros}
              textoAcao="Ver aprovados"
              destino="/empresa/registros?status=APROVADO"
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
            <DashboardResumoCard
              titulo="Recusados"
              valor={resumo.recusados}
              carregando={carregandoRegistros}
              erro={erroRegistros}
              textoAcao="Ver recusados"
              destino="/empresa/registros?status=RECUSADO"
            />
          </Grid>
        </Grid>

        <Grid container spacing={3} alignItems="stretch">
          <Grid size={{ xs: 12, lg: 8 }}>
            <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 }, height: '100%' }}>
              <Stack spacing={2.5}>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  Atividade recente
                </Typography>

                {carregandoRegistros && <AtividadeCarregando />}

                {!carregandoRegistros && !erroRegistros && atividadeRecente.length === 0 && (
                  <Stack spacing={2} alignItems="flex-start">
                    <Typography color="text.secondary">
                      Você ainda não enviou registros de manutenção.
                    </Typography>
                    <Button component={RouterLink} to="/empresa/nova-manutencao" variant="contained">
                      Registrar primeira manutenção
                    </Button>
                  </Stack>
                )}

                {!carregandoRegistros && !erroRegistros && atividadeRecente.length > 0 && (
                  <Stack spacing={1.5}>
                    {atividadeRecente.map((registro) => (
                      <RegistroRecenteEmpresa
                        key={registro.id}
                        registro={registro}
                        aoVerDetalhes={setRegistroSelecionado}
                      />
                    ))}
                  </Stack>
                )}

                {!carregandoRegistros && erroRegistros && (
                  <Typography color="text.secondary">Atividade recente indisponível.</Typography>
                )}
              </Stack>
            </Paper>
          </Grid>

          <Grid size={{ xs: 12, lg: 4 }}>
            <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 }, height: '100%' }}>
              <Stack spacing={2.5}>
                <Box>
                  <Typography component="h2" variant="h5" fontWeight={800}>
                    Ações rápidas
                  </Typography>
                  <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                    Acesse as principais operações da empresa.
                  </Typography>
                </Box>
                <Button component={RouterLink} to="/empresa/nova-manutencao" variant="contained" size="large">
                  Nova manutenção
                </Button>
                <Button component={RouterLink} to="/empresa/registros" variant="outlined" size="large">
                  Ver registros enviados
                </Button>
              </Stack>
            </Paper>
          </Grid>
        </Grid>

        <Grid container spacing={3} alignItems="stretch">
          <Grid size={{ xs: 12, lg: 5 }}>
            <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 }, height: '100%' }}>
              <Stack spacing={2.5}>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  Registros por status
                </Typography>
                {carregandoRegistros ? (
                  <GraficoCarregando />
                ) : erroRegistros ? (
                  <Typography color="text.secondary">Gráfico indisponível.</Typography>
                ) : (
                  <GraficoRegistrosPorStatus resumo={resumo} />
                )}
              </Stack>
            </Paper>
          </Grid>

          <Grid size={{ xs: 12, lg: 7 }}>
            <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 }, height: '100%' }}>
              <Stack spacing={0.5}>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  Registros enviados por mês
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  Últimos 12 meses
                </Typography>
                <Box sx={{ pt: 2 }}>
                  {carregandoRegistros ? (
                    <GraficoCarregando />
                  ) : erroRegistros ? (
                    <Typography color="text.secondary">Gráfico indisponível.</Typography>
                  ) : (
                    <GraficoRegistrosMensais dados={registrosMensais} />
                  )}
                </Box>
              </Stack>
            </Paper>
          </Grid>
        </Grid>
      </Stack>

      <RegistroEnviadoDetalhesDialog
        registro={registroSelecionado}
        aberto={Boolean(registroSelecionado)}
        aoFechar={() => setRegistroSelecionado(null)}
      />
    </Container>
  )
}
