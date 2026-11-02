import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Paper,
  Stack,
  Typography,
  useMediaQuery,
} from '@mui/material'
import { useTheme } from '@mui/material/styles'
import { aprovarRegistro, recusarRegistro } from '../../api/registros'
import {
  apresentarTipoRegistro,
  formatarData,
  formatarDataHora,
  formatarMoeda,
  formatarQuantidade,
  formatarQuilometragem,
} from '../../utils/formatadores'

function apresentarMeses(valor) {
  return `${valor} ${valor === 1 ? 'mês' : 'meses'}`
}

function apresentarEmpresa(registro) {
  return registro.nomeFantasiaEmpresa?.trim() || 'Uma empresa'
}

function mensagemErroOperacao(falha) {
  const status = falha.response?.status
  const mensagemApi = falha.response?.data?.mensagem

  if (!falha.response) {
    return 'Não foi possível concluir a operação.'
  }

  if (status === 403) {
    return 'Você não possui permissão para responder esta solicitação.'
  }

  if (status === 404) {
    return 'Solicitação não encontrada.'
  }

  if (status === 400 || status === 409) {
    return mensagemApi || 'Não foi possível responder esta solicitação no estado atual.'
  }

  if (status !== 401) {
    return 'Não foi possível concluir a operação.'
  }

  return ''
}

function ItemSolicitacao({ item }) {
  const subtotal = Number(item.quantidade) * Number(item.valorUnitario)

  return (
    <Paper variant="outlined" sx={{ p: 2.5 }}>
      <Stack spacing={1.75}>
        <Typography component="h4" variant="h6" fontWeight={800}>
          {item.nomeItem}
        </Typography>

        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, minmax(0, 1fr))' },
            gap: 1.5,
          }}
        >
          <Box>
            <Typography variant="caption" color="text.secondary">
              Quantidade
            </Typography>
            <Typography fontWeight={700}>{formatarQuantidade(item.quantidade)}</Typography>
          </Box>
          <Box>
            <Typography variant="caption" color="text.secondary">
              Valor unitário
            </Typography>
            <Typography fontWeight={700}>{formatarMoeda(item.valorUnitario)}</Typography>
          </Box>
          <Box>
            <Typography variant="caption" color="text.secondary">
              Subtotal
            </Typography>
            <Typography fontWeight={800}>{formatarMoeda(subtotal)}</Typography>
          </Box>
        </Box>

        {(item.intervaloKm != null || item.intervaloMeses != null) && (
          <Box>
            <Typography variant="subtitle2" fontWeight={800} gutterBottom>
              Intervalos recomendados
            </Typography>
            {item.intervaloKm != null && (
              <Typography variant="body2" color="text.secondary">
                Quilometragem: {formatarQuilometragem(item.intervaloKm)}
              </Typography>
            )}
            {item.intervaloMeses != null && (
              <Typography variant="body2" color="text.secondary">
                Tempo: {apresentarMeses(item.intervaloMeses)}
              </Typography>
            )}
          </Box>
        )}

        {(item.quilometragemLimite != null || item.dataLimite != null) && (
          <Box>
            <Typography variant="subtitle2" fontWeight={800} gutterBottom>
              Referências calculadas
            </Typography>
            {item.quilometragemLimite != null && (
              <Typography variant="body2" color="text.secondary">
                Limite estimado: {formatarQuilometragem(item.quilometragemLimite)}
              </Typography>
            )}
            {item.dataLimite != null && (
              <Typography variant="body2" color="text.secondary">
                Data estimada: {formatarData(item.dataLimite)}
              </Typography>
            )}
          </Box>
        )}
      </Stack>
    </Paper>
  )
}

export default function SolicitacaoManutencaoDetalhesDialog({
  registro,
  aberto,
  aoFechar,
  aoResponder,
}) {
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))
  const processandoRef = useRef(false)
  const [acaoConfirmacao, setAcaoConfirmacao] = useState(null)
  const [operacao, setOperacao] = useState('')
  const [operacaoConcluida, setOperacaoConcluida] = useState(false)
  const [erroOperacao, setErroOperacao] = useState('')

  useEffect(() => {
    if (!aberto) return
    processandoRef.current = false
    setAcaoConfirmacao(null)
    setOperacao('')
    setOperacaoConcluida(false)
    setErroOperacao('')
  }, [aberto])

  if (!registro) return null

  const itens = Array.isArray(registro.itens) ? registro.itens : []
  const observacao = registro.observacao?.trim()
  const processando = Boolean(operacao)
  const aprovando = operacao === 'aprovar'
  const recusando = operacao === 'recusar'

  function solicitarFechamento() {
    if (!processandoRef.current) aoFechar()
  }

  function abrirConfirmacao(acao) {
    if (processandoRef.current || operacaoConcluida) return
    setErroOperacao('')
    setAcaoConfirmacao(acao)
  }

  function fecharConfirmacao() {
    if (!processandoRef.current) {
      setAcaoConfirmacao(null)
      setErroOperacao('')
    }
  }

  async function confirmarResposta() {
    if (processandoRef.current || !acaoConfirmacao) return

    const acao = acaoConfirmacao
    processandoRef.current = true
    setOperacao(acao)
    setErroOperacao('')

    let resposta

    try {
      resposta = acao === 'aprovar' ? await aprovarRegistro(registro.id) : await recusarRegistro(registro.id)
    } catch (falha) {
      processandoRef.current = false
      setOperacao('')
      setOperacaoConcluida(false)
      setErroOperacao(mensagemErroOperacao(falha))
      return
    }

    setOperacaoConcluida(true)
    setAcaoConfirmacao(null)
    await aoResponder(acao, resposta)
  }

  return (
    <>
      <Dialog
        open={aberto}
        onClose={solicitarFechamento}
        fullWidth
        maxWidth="md"
        fullScreen={telaPequena}
      >
        <DialogTitle fontWeight={800}>Detalhes da solicitação</DialogTitle>
        <DialogContent dividers>
          <Stack spacing={3}>
            {operacaoConcluida && (
              <Alert severity="success">Resposta registrada. Atualizando as solicitações...</Alert>
            )}

            <Box>
              <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={1.5}>
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    Veículo
                  </Typography>
                  <Typography component="h2" variant="h5" fontWeight={800}>
                    {registro.placaVeiculo || 'Placa não informada'}
                  </Typography>
                  <Chip
                    label={apresentarTipoRegistro(registro.tipo)}
                    color="primary"
                    variant="outlined"
                    size="small"
                    sx={{ mt: 1.25 }}
                  />
                </Box>
                <Typography variant="h5" fontWeight={800} color="secondary.main">
                  {formatarMoeda(registro.valorTotal)}
                </Typography>
              </Stack>

              <Divider sx={{ my: 2.5 }} />

              <Box
                sx={{
                  display: 'grid',
                  gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
                  gap: 2,
                }}
              >
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    Data do registro
                  </Typography>
                  <Typography fontWeight={700}>{formatarDataHora(registro.data)}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    Quilometragem informada
                  </Typography>
                  <Typography fontWeight={700}>{formatarQuilometragem(registro.quilometragem)}</Typography>
                </Box>
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    Enviado por
                  </Typography>
                  <Typography fontWeight={700}>{apresentarEmpresa(registro)}</Typography>
                </Box>
              </Box>
            </Box>

            <Alert severity="info" variant="outlined">
              Ao aprovar, este registro passará a fazer parte do histórico oficial do veículo e poderá atualizar
              sua quilometragem e seus alertas de manutenção.
            </Alert>

            {observacao && (
              <Box component="section">
                <Typography component="h3" variant="h6" fontWeight={800} gutterBottom>
                  Observações
                </Typography>
                <Typography color="text.secondary" sx={{ whiteSpace: 'pre-wrap' }}>
                  {observacao}
                </Typography>
              </Box>
            )}

            <Box component="section">
              <Typography component="h3" variant="h6" fontWeight={800} sx={{ mb: 2 }}>
                Itens
              </Typography>
              {itens.length === 0 ? (
                <Typography color="text.secondary">Nenhum item informado.</Typography>
              ) : (
                <Stack spacing={2}>
                  {itens.map((item, indice) => (
                    <ItemSolicitacao key={item.id ?? `${item.nomeItem}-${indice}`} item={item} />
                  ))}
                </Stack>
              )}
            </Box>
          </Stack>
        </DialogContent>
        <DialogActions sx={{ p: 2.5, flexWrap: 'wrap' }}>
          <Button onClick={solicitarFechamento} disabled={processando || operacaoConcluida} color="inherit">
            Fechar
          </Button>
          <Box sx={{ flexGrow: 1 }} />
          <Button
            variant="outlined"
            color="error"
            onClick={() => abrirConfirmacao('recusar')}
            disabled={processando || operacaoConcluida}
          >
            {recusando ? 'Recusando...' : 'Recusar'}
          </Button>
          <Button
            variant="contained"
            onClick={() => abrirConfirmacao('aprovar')}
            disabled={processando || operacaoConcluida}
          >
            {aprovando ? 'Aprovando...' : 'Aprovar'}
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog open={Boolean(acaoConfirmacao)} onClose={fecharConfirmacao} fullWidth maxWidth="xs">
        <DialogTitle fontWeight={800}>
          {acaoConfirmacao === 'aprovar' ? 'Confirmar aprovação?' : 'Confirmar recusa?'}
        </DialogTitle>
        <DialogContent>
          <Stack spacing={2}>
            <Typography color="text.secondary">
              {acaoConfirmacao === 'aprovar'
                ? 'Após a aprovação, este registro fará parte do histórico oficial do veículo.'
                : 'Tem certeza de que deseja recusar este registro? Ele não será incluído no histórico oficial do veículo.'}
            </Typography>
            {erroOperacao && <Alert severity="error">{erroOperacao}</Alert>}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ p: 2.5 }}>
          <Button onClick={fecharConfirmacao} disabled={processando} color="inherit">
            Cancelar
          </Button>
          <Button
            variant="contained"
            color={acaoConfirmacao === 'recusar' ? 'error' : 'primary'}
            onClick={confirmarResposta}
            disabled={processando || operacaoConcluida}
          >
            {processando && <CircularProgress size={18} color="inherit" sx={{ mr: 1 }} />}
            {aprovando ? 'Aprovando...' : recusando ? 'Recusando...' : acaoConfirmacao === 'aprovar' ? 'Aprovar' : 'Recusar'}
          </Button>
        </DialogActions>
      </Dialog>
    </>
  )
}
