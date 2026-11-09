import { useCallback, useEffect, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Container,
  FormControl,
  Grid,
  InputLabel,
  MenuItem,
  Paper,
  Select,
  Skeleton,
  Stack,
  Typography,
} from '@mui/material'
import { buscarIndicadoresProprietario } from '../api/indicadores'
import { listarMeusVeiculos, listarHistoricoQuilometragem } from '../api/veiculos'
import GraficoGastosMensais from '../components/indicadores/GraficoGastosMensais'
import GraficoQuilometragem from '../components/indicadores/GraficoQuilometragem'
import GraficoRegistrosPorTipo from '../components/indicadores/GraficoRegistrosPorTipo'
import IndicadorResumoCard from '../components/indicadores/IndicadorResumoCard'
import { formatarMoeda } from '../utils/formatadores'

function GraficoCarregando() {
  return <Skeleton variant="rounded" height={310} />
}

export default function IndicadoresProprietarioPage() {
  const [indicadores, setIndicadores] = useState(null)
  const [veiculos, setVeiculos] = useState([])
  const [veiculoSelecionado, setVeiculoSelecionado] = useState('')
  const [historicoQuilometragem, setHistoricoQuilometragem] = useState([])
  const [carregandoIndicadores, setCarregandoIndicadores] = useState(true)
  const [carregandoVeiculos, setCarregandoVeiculos] = useState(true)
  const [carregandoQuilometragem, setCarregandoQuilometragem] = useState(false)
  const [erroIndicadores, setErroIndicadores] = useState(false)
  const [erroVeiculos, setErroVeiculos] = useState(false)
  const [erroQuilometragem, setErroQuilometragem] = useState(false)
  const requisicaoQuilometragem = useRef(0)

  const carregarIndicadores = useCallback(async () => {
    setCarregandoIndicadores(true)
    setErroIndicadores(false)
    try {
      setIndicadores(await buscarIndicadoresProprietario())
    } catch (falha) {
      if (falha.response?.status !== 401) setErroIndicadores(true)
      setIndicadores(null)
    } finally {
      setCarregandoIndicadores(false)
    }
  }, [])

  const carregarVeiculos = useCallback(async () => {
    setCarregandoVeiculos(true)
    setErroVeiculos(false)
    try {
      const resposta = await listarMeusVeiculos()
      const lista = Array.isArray(resposta) ? resposta : []
      setVeiculos(lista)
      setVeiculoSelecionado((atual) =>
        lista.some((veiculo) => veiculo.id === atual) ? atual : (lista[0]?.id ?? ''),
      )
    } catch (falha) {
      if (falha.response?.status !== 401) setErroVeiculos(true)
      setVeiculos([])
      setVeiculoSelecionado('')
    } finally {
      setCarregandoVeiculos(false)
    }
  }, [])

  const carregarQuilometragens = useCallback(async () => {
    if (veiculoSelecionado === '') {
      setHistoricoQuilometragem([])
      setCarregandoQuilometragem(false)
      return
    }

    const requisicaoAtual = requisicaoQuilometragem.current + 1
    requisicaoQuilometragem.current = requisicaoAtual
    setCarregandoQuilometragem(true)
    setErroQuilometragem(false)
    try {
      const resposta = await listarHistoricoQuilometragem(veiculoSelecionado)
      if (requisicaoAtual === requisicaoQuilometragem.current) {
        setHistoricoQuilometragem(Array.isArray(resposta) ? resposta : [])
      }
    } catch (falha) {
      if (requisicaoAtual === requisicaoQuilometragem.current) {
        if (falha.response?.status !== 401) setErroQuilometragem(true)
        setHistoricoQuilometragem([])
      }
    } finally {
      if (requisicaoAtual === requisicaoQuilometragem.current) setCarregandoQuilometragem(false)
    }
  }, [veiculoSelecionado])

  useEffect(() => {
    carregarIndicadores()
    carregarVeiculos()
  }, [carregarIndicadores, carregarVeiculos])

  useEffect(() => {
    carregarQuilometragens()
  }, [carregarQuilometragens])

  const periodoMeses = indicadores?.periodoMeses ?? 12

  return (
    <Container component="main" maxWidth="xl" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Indicadores
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Dados dos últimos {periodoMeses} meses.
          </Typography>
        </Box>

        {erroIndicadores && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={carregarIndicadores}>
                Tentar novamente
              </Button>
            }
          >
            Não foi possível carregar os indicadores.
          </Alert>
        )}

        <Grid container spacing={2.5}>
          <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
            <IndicadorResumoCard
              titulo="Serviços de manutenção"
              valor={indicadores?.totalServicosManutencao ?? '—'}
              carregando={carregandoIndicadores}
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
            <IndicadorResumoCard
              titulo="Gastos com manutenção"
              valor={indicadores ? formatarMoeda(indicadores.gastoManutencoes) : '—'}
              carregando={carregandoIndicadores}
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
            <IndicadorResumoCard
              titulo="Média por serviço"
              valor={indicadores ? formatarMoeda(indicadores.mediaPorServicoManutencao) : '—'}
              carregando={carregandoIndicadores}
            />
          </Grid>
          <Grid size={{ xs: 12, sm: 6, lg: 3 }}>
            <IndicadorResumoCard
              titulo="Gastos com abastecimento"
              valor={indicadores ? formatarMoeda(indicadores.gastoAbastecimentos) : '—'}
              carregando={carregandoIndicadores}
            />
          </Grid>
        </Grid>

        <Grid container spacing={3} alignItems="stretch">
          <Grid size={{ xs: 12, lg: 7 }}>
            <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 }, height: '100%' }}>
              <Stack spacing={2.5}>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  Gastos nos últimos 12 meses
                </Typography>
                {carregandoIndicadores ? (
                  <GraficoCarregando />
                ) : erroIndicadores ? (
                  <Typography color="text.secondary">Gráfico indisponível.</Typography>
                ) : (
                  <GraficoGastosMensais dados={indicadores?.gastosPorMes ?? []} />
                )}
              </Stack>
            </Paper>
          </Grid>

          <Grid size={{ xs: 12, lg: 5 }}>
            <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 }, height: '100%' }}>
              <Stack spacing={2.5}>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  Registros por tipo
                </Typography>
                {carregandoIndicadores ? (
                  <GraficoCarregando />
                ) : erroIndicadores ? (
                  <Typography color="text.secondary">Gráfico indisponível.</Typography>
                ) : (
                  <GraficoRegistrosPorTipo dados={indicadores?.registrosPorTipo ?? []} />
                )}
              </Stack>
            </Paper>
          </Grid>
        </Grid>

        <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 3.5 } }}>
          <Stack spacing={2.5}>
            <Stack
              direction={{ xs: 'column', md: 'row' }}
              justifyContent="space-between"
              alignItems={{ xs: 'stretch', md: 'center' }}
              spacing={2}
            >
              <Box>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  Evolução da quilometragem
                </Typography>
                <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                  Histórico individual do veículo selecionado.
                </Typography>
              </Box>

              {!carregandoVeiculos && !erroVeiculos && veiculos.length > 0 && (
                <FormControl size="small" sx={{ minWidth: { xs: '100%', md: 300 } }}>
                  <InputLabel id="veiculo-indicadores-label">Veículo</InputLabel>
                  <Select
                    labelId="veiculo-indicadores-label"
                    value={veiculoSelecionado}
                    label="Veículo"
                    onChange={(evento) => setVeiculoSelecionado(evento.target.value)}
                  >
                    {veiculos.map((veiculo) => (
                      <MenuItem key={veiculo.id} value={veiculo.id}>
                        {veiculo.marca} {veiculo.modelo} - {veiculo.placa}
                      </MenuItem>
                    ))}
                  </Select>
                </FormControl>
              )}
            </Stack>

            {carregandoVeiculos && <GraficoCarregando />}

            {!carregandoVeiculos && erroVeiculos && (
              <Alert
                severity="error"
                action={
                  <Button color="inherit" size="small" onClick={carregarVeiculos}>
                    Tentar novamente
                  </Button>
                }
              >
                Não foi possível carregar os veículos.
              </Alert>
            )}

            {!carregandoVeiculos && !erroVeiculos && veiculos.length === 0 && (
              <Typography color="text.secondary">
                Cadastre um veículo para visualizar sua evolução de quilometragem.
              </Typography>
            )}

            {!carregandoVeiculos && !erroVeiculos && veiculos.length > 0 && carregandoQuilometragem && (
              <GraficoCarregando />
            )}

            {!carregandoVeiculos && !erroVeiculos && veiculos.length > 0 && !carregandoQuilometragem &&
              erroQuilometragem && (
                <Alert
                  severity="error"
                  action={
                    <Button color="inherit" size="small" onClick={carregarQuilometragens}>
                      Tentar novamente
                    </Button>
                  }
                >
                  Não foi possível carregar a evolução de quilometragem.
                </Alert>
              )}

            {!carregandoVeiculos && !erroVeiculos && veiculos.length > 0 && !carregandoQuilometragem &&
              !erroQuilometragem && <GraficoQuilometragem registros={historicoQuilometragem} />}
          </Stack>
        </Paper>
      </Stack>
    </Container>
  )
}
