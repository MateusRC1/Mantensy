import { useCallback, useEffect, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Container,
  Divider,
  Grid,
  Paper,
  Skeleton,
  Snackbar,
  Stack,
  Typography,
} from '@mui/material'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { listarAlertasPorVeiculo } from '../api/alertas'
import { listarRegistrosPorVeiculo } from '../api/registros'
import { cancelarTransferencia, listarTransferenciasPendentesEnviadas } from '../api/transferencias'
import {
  buscarVeiculoPorId,
  enviarFotoVeiculo,
  listarHistoricoQuilometragem,
  removerFotoVeiculo,
} from '../api/veiculos'
import AlertasVeiculo from '../components/alertas/AlertasVeiculo'
import HistoricoManutencoes from '../components/registros/HistoricoManutencoes'
import RegistroVeiculoCadastroDialog from '../components/registros/RegistroVeiculoCadastroDialog'
import ConfirmacaoTransferenciaDialog from '../components/transferencias/ConfirmacaoTransferenciaDialog'
import TransferirVeiculoDialog from '../components/transferencias/TransferirVeiculoDialog'
import AutorizacaoOficinaDialog from '../components/veiculos/AutorizacaoOficinaDialog'
import AtualizarQuilometragemDialog from '../components/veiculos/AtualizarQuilometragemDialog'
import EncerrarPropriedadeDialog from '../components/veiculos/EncerrarPropriedadeDialog'
import ConfirmacaoRemocaoFotoDialog from '../components/veiculos/ConfirmacaoRemocaoFotoDialog'
import FotoVeiculo from '../components/veiculos/FotoVeiculo'
import FotoVeiculoAmpliadaDialog from '../components/veiculos/FotoVeiculoAmpliadaDialog'
import HistoricoQuilometragem from '../components/veiculos/HistoricoQuilometragem'
import VeiculoEdicaoDialog from '../components/veiculos/VeiculoEdicaoDialog'
import { obterMensagemErroFoto, validarArquivoFotoVeiculo } from '../utils/fotoVeiculo'
import { apresentarTipoCombustivel, formatarQuilometragem } from '../utils/formatadores'

function DetalhesCarregando() {
  return (
    <Stack spacing={3} aria-label="Carregando veículo">
      <Paper variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
        <Skeleton variant="text" width="55%" height={48} />
        <Skeleton variant="text" width={110} height={28} />
        <Skeleton variant="text" width="35%" sx={{ mt: 2 }} />
      </Paper>
      <Paper variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
        <Skeleton variant="text" width={170} />
        <Skeleton variant="text" width={210} height={55} />
        <Skeleton variant="rounded" width={210} height={42} sx={{ mt: 1 }} />
      </Paper>
    </Stack>
  )
}

function mensagemErroHistorico(falha) {
  const status = falha.response?.status

  if (!falha.response) {
    return 'Não foi possível conectar ao servidor para carregar o histórico.'
  }

  if (status === 403) {
    return 'Você não possui permissão para acessar o histórico deste veículo.'
  }

  if (status === 404) {
    return 'Veículo não encontrado.'
  }

  if (status !== 401) {
    return 'Não foi possível carregar o histórico de quilometragem. Tente novamente.'
  }

  return ''
}

function mensagemErroRegistros(falha) {
  const status = falha.response?.status

  if (status === 403) {
    return 'Você não possui permissão para visualizar o histórico deste veículo.'
  }

  if (status === 404) {
    return 'Veículo não encontrado.'
  }

  if (status !== 401) {
    return 'Não foi possível carregar o histórico de manutenções.'
  }

  return ''
}

function mensagemErroAlertas(falha) {
  const status = falha.response?.status

  if (status === 403) {
    return 'Você não possui permissão para acessar os alertas deste veículo.'
  }

  if (status !== 401) {
    return 'Não foi possível carregar os alertas.'
  }

  return ''
}

export default function VeiculoDetalhesPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [veiculo, setVeiculo] = useState(null)
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')
  const [historico, setHistorico] = useState([])
  const [carregandoHistorico, setCarregandoHistorico] = useState(false)
  const [erroHistorico, setErroHistorico] = useState('')
  const [registros, setRegistros] = useState([])
  const [carregandoRegistros, setCarregandoRegistros] = useState(false)
  const [erroRegistros, setErroRegistros] = useState('')
  const [alertas, setAlertas] = useState([])
  const [carregandoAlertas, setCarregandoAlertas] = useState(false)
  const [erroAlertas, setErroAlertas] = useState('')
  const [dialogQuilometragemAberto, setDialogQuilometragemAberto] = useState(false)
  const [dialogRegistroAberto, setDialogRegistroAberto] = useState(false)
  const [dialogAutorizacaoAberto, setDialogAutorizacaoAberto] = useState(false)
  const [dialogTransferenciaAberto, setDialogTransferenciaAberto] = useState(false)
  const [dialogEncerramentoAberto, setDialogEncerramentoAberto] = useState(false)
  const [dialogEdicaoAberto, setDialogEdicaoAberto] = useState(false)
  const [confirmacaoCancelamentoAberta, setConfirmacaoCancelamentoAberta] = useState(false)
  const [transferenciaPendente, setTransferenciaPendente] = useState(null)
  const [carregandoTransferencia, setCarregandoTransferencia] = useState(false)
  const [erroTransferencia, setErroTransferencia] = useState('')
  const [alertaInicialRegistro, setAlertaInicialRegistro] = useState(null)
  const [mensagemSucesso, setMensagemSucesso] = useState('')
  const [chaveAtualizacaoFoto, setChaveAtualizacaoFoto] = useState(0)
  const [urlFoto, setUrlFoto] = useState('')
  const [erroOperacaoFoto, setErroOperacaoFoto] = useState('')
  const [processandoFoto, setProcessandoFoto] = useState(false)
  const [fotoAmpliadaAberta, setFotoAmpliadaAberta] = useState(false)
  const [confirmacaoRemocaoFotoAberta, setConfirmacaoRemocaoFotoAberta] = useState(false)
  const processandoFotoRef = useRef(false)

  const carregarHistorico = useCallback(async () => {
    setCarregandoHistorico(true)
    setErroHistorico('')

    try {
      const resposta = await listarHistoricoQuilometragem(id)
      setHistorico(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setErroHistorico(mensagemErroHistorico(falha))
    } finally {
      setCarregandoHistorico(false)
    }
  }, [id])

  const carregarRegistros = useCallback(async () => {
    setCarregandoRegistros(true)
    setErroRegistros('')

    try {
      const resposta = await listarRegistrosPorVeiculo(id)
      setRegistros(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setErroRegistros(mensagemErroRegistros(falha))
    } finally {
      setCarregandoRegistros(false)
    }
  }, [id])

  const carregarAlertas = useCallback(async () => {
    setCarregandoAlertas(true)
    setErroAlertas('')
    setAlertas([])

    try {
      const resposta = await listarAlertasPorVeiculo(id)
      setAlertas(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setErroAlertas(mensagemErroAlertas(falha))
    } finally {
      setCarregandoAlertas(false)
    }
  }, [id])

  const carregarTransferenciaPendente = useCallback(async () => {
    setCarregandoTransferencia(true)
    setErroTransferencia('')

    try {
      const resposta = await listarTransferenciasPendentesEnviadas()
      const transferencias = Array.isArray(resposta) ? resposta : []
      setTransferenciaPendente(
        transferencias.find((transferencia) => String(transferencia.veiculoId) === String(id)) || null,
      )
    } catch (falha) {
      setTransferenciaPendente(null)
      if (falha.response?.status !== 401) {
        setErroTransferencia('Não foi possível verificar as transferências deste veículo.')
      }
    } finally {
      setCarregandoTransferencia(false)
    }
  }, [id])

  useEffect(() => {
    let ativo = true

    async function carregarVeiculo() {
      setCarregando(true)
      setErro('')
      setVeiculo(null)
      setHistorico([])
      setErroHistorico('')
      setRegistros([])
      setErroRegistros('')
      setAlertas([])
      setErroAlertas('')
      setTransferenciaPendente(null)
      setErroTransferencia('')
      setErroOperacaoFoto('')
      setUrlFoto('')
      setFotoAmpliadaAberta(false)

      try {
        const resposta = await buscarVeiculoPorId(id)

        if (ativo) {
          setVeiculo(resposta)
          carregarHistorico()
          carregarRegistros()
          carregarAlertas()
          carregarTransferenciaPendente()
        }
      } catch (falha) {
        if (!ativo) return

        const status = falha.response?.status
        if (!falha.response) {
          setErro('Não foi possível conectar ao servidor para carregar o veículo.')
        } else if (status === 403) {
          setErro('Você não possui permissão para acessar este veículo.')
        } else if (status === 404 || status === 400) {
          setErro('Veículo não encontrado.')
        } else if (status !== 401) {
          setErro('Não foi possível carregar o veículo. Tente novamente.')
        }
      } finally {
        if (ativo) setCarregando(false)
      }
    }

    carregarVeiculo()

    return () => {
      ativo = false
    }
  }, [id, carregarHistorico, carregarRegistros, carregarAlertas, carregarTransferenciaPendente])

  function concluirAtualizacao(novaQuilometragem) {
    setVeiculo((atual) => ({ ...atual, quilometragemAtual: novaQuilometragem }))
    setDialogQuilometragemAberto(false)
    setMensagemSucesso('Quilometragem atualizada com sucesso.')
    carregarHistorico()
    carregarAlertas()
  }

  function concluirEdicao(veiculoAtualizado, opcoes = {}) {
    setVeiculo(veiculoAtualizado)
    if (opcoes.fotoAtualizada) {
      setChaveAtualizacaoFoto((atual) => atual + 1)
    }
    if (!opcoes.manterAberto) setDialogEdicaoAberto(false)
    setMensagemSucesso(opcoes.mensagem || 'Veículo atualizado com sucesso.')
  }

  async function alterarFoto(evento) {
    const arquivo = evento.target.files?.[0] || null
    evento.target.value = ''
    if (!arquivo || processandoFotoRef.current) return

    const erroArquivo = validarArquivoFotoVeiculo(arquivo)
    if (erroArquivo) {
      setErroOperacaoFoto(erroArquivo)
      return
    }

    processandoFotoRef.current = true
    setProcessandoFoto(true)
    setErroOperacaoFoto('')
    try {
      await enviarFotoVeiculo(veiculo.id, arquivo)
      setVeiculo((atual) => ({ ...atual, possuiFoto: true }))
      setChaveAtualizacaoFoto((atual) => atual + 1)
      setMensagemSucesso(veiculo.possuiFoto
        ? 'Foto substituída com sucesso.'
        : 'Foto adicionada com sucesso.')
    } catch (falha) {
      setErroOperacaoFoto(obterMensagemErroFoto(falha))
    } finally {
      processandoFotoRef.current = false
      setProcessandoFoto(false)
    }
  }

  async function confirmarRemocaoFoto() {
    if (processandoFotoRef.current) return

    processandoFotoRef.current = true
    setProcessandoFoto(true)
    setErroOperacaoFoto('')
    try {
      await removerFotoVeiculo(veiculo.id)
      setVeiculo((atual) => ({ ...atual, possuiFoto: false }))
      setChaveAtualizacaoFoto((atual) => atual + 1)
      setConfirmacaoRemocaoFotoAberta(false)
      setFotoAmpliadaAberta(false)
      setMensagemSucesso('Foto removida com sucesso.')
    } catch (falha) {
      setErroOperacaoFoto(obterMensagemErroFoto(falha, 'remover'))
    } finally {
      processandoFotoRef.current = false
      setProcessandoFoto(false)
    }
  }

  function abrirCadastroRegistro(alerta = null) {
    setAlertaInicialRegistro(alerta)
    setDialogRegistroAberto(true)
  }

  function fecharCadastroRegistro() {
    setDialogRegistroAberto(false)
    setAlertaInicialRegistro(null)
  }

  function concluirCadastroRegistro(registro) {
    fecharCadastroRegistro()
    setMensagemSucesso('Registro salvo com sucesso.')
    setVeiculo((atual) => ({ ...atual, quilometragemAtual: registro.quilometragem }))

    buscarVeiculoPorId(id)
      .then((resposta) => setVeiculo(resposta))
      .catch(() => {})
    carregarHistorico()
    carregarRegistros()
    carregarAlertas()
  }

  function concluirSolicitacaoTransferencia(transferencia) {
    setTransferenciaPendente(transferencia)
    setDialogTransferenciaAberto(false)
    setMensagemSucesso('Transferência solicitada com sucesso.')
  }

  async function concluirCancelamentoTransferencia() {
    await carregarTransferenciaPendente()
    setConfirmacaoCancelamentoAberta(false)
    setMensagemSucesso('Transferência cancelada.')
  }

  function concluirEncerramentoPropriedade() {
    setDialogEncerramentoAberto(false)
    navigate('/proprietario/veiculos', {
      replace: true,
      state: { mensagem: 'Propriedade encerrada com sucesso.' },
    })
  }

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Button component={Link} to="/proprietario/veiculos" color="inherit" sx={{ mb: 1 }}>
            Voltar para meus veículos
          </Button>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Detalhes do veículo
          </Typography>
        </Box>

        {carregando && <DetalhesCarregando />}

        {!carregando && erro && <Alert severity="error">{erro}</Alert>}

        {!carregando && !erro && veiculo && (
          <>
            <Paper
              component="section"
              variant="outlined"
              sx={{
                p: { xs: 3, sm: 4 },
                borderColor: 'primary.main',
                bgcolor: 'rgba(11, 95, 255, 0.04)',
              }}
            >
              <Stack spacing={3}>
                <Stack
                  direction={{ xs: 'column', md: 'row' }}
                  alignItems={{ xs: 'stretch', md: 'flex-start' }}
                  spacing={3}
                >
                  <Box sx={{ width: { xs: '100%', md: 330 }, flexShrink: 0 }}>
                    <FotoVeiculo
                      veiculoId={veiculo.id}
                      possuiFoto={Boolean(veiculo.possuiFoto)}
                      chaveAtualizacao={chaveAtualizacaoFoto}
                      alt={`Foto de ${veiculo.marca} ${veiculo.modelo}`}
                      altura={210}
                      aoAmpliar={() => setFotoAmpliadaAberta(true)}
                      aoUrlAlterada={setUrlFoto}
                      sx={{ borderRadius: 2, border: 1, borderColor: 'divider' }}
                    />

                    <Stack direction={{ xs: 'column', sm: 'row', md: 'column', lg: 'row' }} spacing={1} sx={{ mt: 1.5 }}>
                      <Button
                        component="label"
                        variant="outlined"
                        size="small"
                        disabled={processandoFoto}
                        sx={{ flex: 1 }}
                      >
                        {processandoFoto ? (
                          <CircularProgress size={18} color="inherit" aria-label="Enviando foto" />
                        ) : veiculo.possuiFoto ? 'Alterar foto' : 'Adicionar foto'}
                        <input
                          type="file"
                          accept="image/jpeg,image/png"
                          hidden
                          disabled={processandoFoto}
                          onChange={alterarFoto}
                        />
                      </Button>
                      {veiculo.possuiFoto && (
                        <Button
                          variant="text"
                          size="small"
                          disabled={!urlFoto || processandoFoto}
                          onClick={() => setFotoAmpliadaAberta(true)}
                        >
                          Ampliar
                        </Button>
                      )}
                      {veiculo.possuiFoto && (
                        <Button
                          color="error"
                          size="small"
                          disabled={processandoFoto}
                          onClick={() => {
                            setErroOperacaoFoto('')
                            setConfirmacaoRemocaoFotoAberta(true)
                          }}
                        >
                          Remover
                        </Button>
                      )}
                    </Stack>
                    {erroOperacaoFoto && (
                      <Alert severity="error" sx={{ mt: 1.5 }}>
                        {erroOperacaoFoto}
                      </Alert>
                    )}
                  </Box>

                  <Box sx={{ flexGrow: 1 }}>
                    <Typography component="h2" variant="h4" fontWeight={800}>
                      {veiculo.marca} {veiculo.modelo}
                    </Typography>
                    <Typography color="primary.main" fontWeight={800} sx={{ mt: 0.5 }}>
                      {veiculo.placa}
                    </Typography>
                    {veiculo.ano != null && (
                      <Typography color="text.secondary" sx={{ mt: 1 }}>
                        Ano {veiculo.ano}
                      </Typography>
                    )}
                    <Typography color="text.secondary" sx={{ mt: veiculo.ano == null ? 1 : 0.5 }}>
                      Combustível: {apresentarTipoCombustivel(veiculo.tipoCombustivel)}
                    </Typography>
                  </Box>
                </Stack>

                <Divider />

                {erroTransferencia && (
                  <Alert
                    severity="error"
                    action={
                      <Button color="inherit" size="small" onClick={carregarTransferenciaPendente}>
                        Tentar novamente
                      </Button>
                    }
                  >
                    {erroTransferencia}
                  </Alert>
                )}

                {transferenciaPendente && (
                  <Alert
                    severity="warning"
                    action={
                      <Button
                        color="inherit"
                        size="small"
                        onClick={() => setConfirmacaoCancelamentoAberta(true)}
                      >
                        Cancelar transferência
                      </Button>
                    }
                  >
                    Transferência aguardando resposta de {transferenciaPendente.nomeDestinatario}.
                  </Alert>
                )}

                <Stack
                  direction={{ xs: 'column', sm: 'row' }}
                  justifyContent="space-between"
                  alignItems={{ xs: 'stretch', sm: 'center' }}
                  spacing={2.5}
                >
                  <Box>
                    <Typography color="text.secondary" fontWeight={600}>
                      Quilometragem atual
                    </Typography>
                    <Typography variant="h3" color="secondary.main" fontWeight={800} sx={{ mt: 0.5 }}>
                      {formatarQuilometragem(veiculo.quilometragemAtual)}
                    </Typography>
                  </Box>
                  <Box
                    sx={{
                      display: 'flex',
                      flexDirection: { xs: 'column', sm: 'row' },
                      flexWrap: 'wrap',
                      gap: 1.5,
                      justifyContent: { sm: 'flex-end' },
                    }}
                  >
                    <Button variant="contained" onClick={() => abrirCadastroRegistro()}>
                      Registrar serviço
                    </Button>
                    <Button variant="outlined" onClick={() => setDialogAutorizacaoAberto(true)}>
                      Autorizar oficina
                    </Button>
                    <Button variant="outlined" onClick={() => setDialogQuilometragemAberto(true)}>
                      Atualizar quilometragem
                    </Button>
                    <Button variant="outlined" onClick={() => setDialogEdicaoAberto(true)}>
                      Editar veículo
                    </Button>
                    {!transferenciaPendente && (
                      <Button
                        variant="outlined"
                        color="secondary"
                        disabled={carregandoTransferencia || Boolean(erroTransferencia)}
                        onClick={() => setDialogTransferenciaAberto(true)}
                      >
                        Transferir veículo
                      </Button>
                    )}
                    <Button
                      variant="text"
                      color="error"
                      onClick={() => setDialogEncerramentoAberto(true)}
                    >
                      Encerrar propriedade
                    </Button>
                  </Box>
                </Stack>
              </Stack>
            </Paper>

            <Grid container spacing={3} alignItems="flex-start">
              <Grid size={{ xs: 12, md: 8 }}>
                <Stack spacing={3}>
                  <AlertasVeiculo
                    alertas={alertas}
                    quilometragemAtual={veiculo.quilometragemAtual}
                    carregando={carregandoAlertas}
                    erro={erroAlertas}
                    aoTentarNovamente={carregarAlertas}
                    aoRegistrarManutencao={abrirCadastroRegistro}
                  />

                  <HistoricoManutencoes
                    registros={registros}
                    carregando={carregandoRegistros}
                    erro={erroRegistros}
                    aoTentarNovamente={carregarRegistros}
                    limite={6}
                    linkHistoricoCompleto={`/proprietario/veiculos/${id}/manutencoes`}
                  />
                </Stack>
              </Grid>

              <Grid size={{ xs: 12, md: 4 }}>
                <HistoricoQuilometragem
                  registros={historico}
                  carregando={carregandoHistorico}
                  erro={erroHistorico}
                  aoTentarNovamente={carregarHistorico}
                  limite={6}
                  compacto
                  linkHistoricoCompleto={`/proprietario/veiculos/${id}/quilometragens`}
                />
              </Grid>
            </Grid>

            <AtualizarQuilometragemDialog
              aberto={dialogQuilometragemAberto}
              veiculoId={veiculo.id}
              quilometragemAtual={veiculo.quilometragemAtual}
              aoFechar={() => setDialogQuilometragemAberto(false)}
              aoAtualizar={concluirAtualizacao}
            />

            <RegistroVeiculoCadastroDialog
              aberto={dialogRegistroAberto}
              veiculo={veiculo}
              alertas={alertas}
              alertaInicial={alertaInicialRegistro}
              aoFechar={fecharCadastroRegistro}
              aoCadastrar={concluirCadastroRegistro}
            />

            <AutorizacaoOficinaDialog
              aberto={dialogAutorizacaoAberto}
              veiculoId={veiculo.id}
              aoFechar={() => setDialogAutorizacaoAberto(false)}
            />

            <TransferirVeiculoDialog
              aberto={dialogTransferenciaAberto}
              veiculo={veiculo}
              aoFechar={() => setDialogTransferenciaAberto(false)}
              aoSolicitar={concluirSolicitacaoTransferencia}
            />

            <EncerrarPropriedadeDialog
              aberto={dialogEncerramentoAberto}
              veiculo={veiculo}
              aoFechar={() => setDialogEncerramentoAberto(false)}
              aoEncerrar={concluirEncerramentoPropriedade}
            />

            <VeiculoEdicaoDialog
              aberto={dialogEdicaoAberto}
              veiculo={veiculo}
              aoFechar={() => setDialogEdicaoAberto(false)}
              aoAtualizar={concluirEdicao}
            />

            <ConfirmacaoTransferenciaDialog
              aberto={confirmacaoCancelamentoAberta}
              titulo="Cancelar transferência"
              descricao="Ao cancelar, o veículo continuará vinculado à sua conta e o destinatário não poderá mais aceitar esta solicitação."
              textoConfirmar="Cancelar transferência"
              corConfirmar="error"
              aoConfirmar={() => cancelarTransferencia(transferenciaPendente.id)}
              aoFechar={() => setConfirmacaoCancelamentoAberta(false)}
              aoConcluir={concluirCancelamentoTransferencia}
            />

            <FotoVeiculoAmpliadaDialog
              aberto={fotoAmpliadaAberta}
              url={urlFoto}
              alt={`Foto ampliada de ${veiculo.marca} ${veiculo.modelo}`}
              aoFechar={() => setFotoAmpliadaAberta(false)}
            />

            <ConfirmacaoRemocaoFotoDialog
              aberto={confirmacaoRemocaoFotoAberta}
              processando={processandoFoto}
              erro={erroOperacaoFoto}
              aoConfirmar={confirmarRemocaoFoto}
              aoFechar={() => {
                setConfirmacaoRemocaoFotoAberta(false)
                setErroOperacaoFoto('')
              }}
            />
          </>
        )}
      </Stack>

      <Snackbar
        open={Boolean(mensagemSucesso)}
        autoHideDuration={5000}
        onClose={() => setMensagemSucesso('')}
        message={mensagemSucesso}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
      />
    </Container>
  )
}
