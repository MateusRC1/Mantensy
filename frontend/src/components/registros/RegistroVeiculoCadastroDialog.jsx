import { useEffect, useMemo, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
  Typography,
  useMediaQuery,
  useTheme,
} from '@mui/material'
import { cadastrarRegistro } from '../../api/registros'
import { obterCombustiveisPermitidos } from '../../constants/produtosRegistro'
import { formatarMoeda } from '../../utils/formatadores'
import RegistroItemForm, { tipoPermiteIntervalos } from './RegistroItemForm'

const TIPOS_REGISTRO = [
  { valor: 'MANUTENCAO', rotulo: 'Manutenção' },
  { valor: 'TROCA_OLEO', rotulo: 'Troca de óleo' },
  { valor: 'ABASTECIMENTO', rotulo: 'Abastecimento' },
]

function permiteResolverAlertas(tipo) {
  return tipo === 'MANUTENCAO' || tipo === 'TROCA_OLEO'
}

let proximaChaveItem = 0

function criarItem(alertaInicial = null) {
  proximaChaveItem += 1
  return {
    chave: proximaChaveItem,
    nomeItem: alertaInicial?.nomeItem || '',
    quantidade: '',
    valorUnitario: '',
    intervaloKm: '',
    intervaloMeses: '',
    alertasResolvidosIds: alertaInicial?.id != null ? [alertaInicial.id] : [],
  }
}

function obterDataHoraLocalAtual() {
  const agora = new Date()
  const dataLocal = new Date(agora.getTime() - agora.getTimezoneOffset() * 60_000)
  return dataLocal.toISOString().slice(0, 16)
}

function converterNumeroDecimal(valor) {
  if (typeof valor === 'number') return valor
  const texto = String(valor).trim().replace(',', '.')
  return texto === '' ? Number.NaN : Number(texto)
}

function inteiroPositivoOuVazio(valor) {
  if (valor === '') return null
  const numero = Number(valor)
  return Number.isInteger(numero) && numero > 0 ? numero : Number.NaN
}

function criarEstadoInicial(veiculo, alertaInicial) {
  return {
    tipo: 'MANUTENCAO',
    data: obterDataHoraLocalAtual(),
    quilometragem: String(veiculo?.quilometragemAtual ?? ''),
    observacao: '',
    itens: [criarItem(alertaInicial)],
  }
}

function mensagemErroCadastro(falha) {
  const status = falha.response?.status

  if (!falha.response) {
    return 'Não foi possível salvar o registro.'
  }

  if (status === 403) {
    return 'Você não possui permissão para registrar serviços neste veículo.'
  }

  if (status === 404) {
    return 'Veículo não encontrado.'
  }

  if (status === 400) {
    const resposta = falha.response.data
    const primeiroErroDeCampo = resposta?.campos && Object.values(resposta.campos)[0]
    return primeiroErroDeCampo || resposta?.mensagem || 'Verifique os dados informados.'
  }

  if (status !== 401) {
    return 'Não foi possível salvar o registro.'
  }

  return ''
}

export default function RegistroVeiculoCadastroDialog({
  aberto,
  veiculo,
  alertas = [],
  alertaInicial = null,
  aoFechar,
  aoCadastrar,
}) {
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))
  const [formulario, setFormulario] = useState(() => criarEstadoInicial(veiculo, alertaInicial))
  const [erros, setErros] = useState({ itens: [] })
  const [erroEnvio, setErroEnvio] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [salvoComSucesso, setSalvoComSucesso] = useState(false)
  const enviandoRef = useRef(false)

  useEffect(() => {
    if (!aberto) return
    enviandoRef.current = false
    setEnviando(false)
    setSalvoComSucesso(false)
    setFormulario(criarEstadoInicial(veiculo, alertaInicial))
    setErros({ itens: [] })
    setErroEnvio('')
  }, [aberto])

  const totalEstimado = useMemo(
    () =>
      formulario.itens.reduce((total, item) => {
        const quantidade = converterNumeroDecimal(item.quantidade)
        const valorUnitario = converterNumeroDecimal(item.valorUnitario)
        if (
          !Number.isFinite(quantidade) ||
          quantidade <= 0 ||
          !Number.isFinite(valorUnitario) ||
          valorUnitario < 0
        ) {
          return total
        }
        return total + quantidade * valorUnitario
      }, 0),
    [formulario.itens],
  )

  function alterarCampo(campo, valor) {
    setFormulario((atual) => {
      if (campo === 'tipo') {
        const mudouRegraDoItem =
          atual.tipo !== valor && (atual.tipo === 'ABASTECIMENTO' || valor === 'ABASTECIMENTO')
        return {
          ...atual,
          tipo: valor,
          itens: atual.itens.map((item) => ({
            ...item,
            nomeItem: mudouRegraDoItem ? '' : item.nomeItem,
            alertasResolvidosIds: permiteResolverAlertas(valor) ? item.alertasResolvidosIds : [],
            intervaloKm: tipoPermiteIntervalos(valor) ? item.intervaloKm : '',
            intervaloMeses: tipoPermiteIntervalos(valor) ? item.intervaloMeses : '',
          })),
        }
      }
      return { ...atual, [campo]: valor }
    })
    setErros((atual) => (campo === 'tipo' ? { itens: [] } : { ...atual, [campo]: '' }))
    setErroEnvio('')
  }

  function alterarItem(chave, campo, valor) {
    setFormulario((atual) => ({
      ...atual,
      itens: atual.itens.map((item) => (item.chave === chave ? { ...item, [campo]: valor } : item)),
    }))
    setErros((atual) => ({
      ...atual,
      itens: atual.itens.map((itemErro, indice) =>
        formulario.itens[indice]?.chave === chave ? { ...itemErro, [campo]: '' } : itemErro,
      ),
    }))
    setErroEnvio('')
  }

  function adicionarItem() {
    setFormulario((atual) => ({ ...atual, itens: [...atual.itens, criarItem()] }))
    setErros({ itens: [] })
    setErroEnvio('')
  }

  function removerItem(chave) {
    setFormulario((atual) => ({ ...atual, itens: atual.itens.filter((item) => item.chave !== chave) }))
    setErros({ itens: [] })
    setErroEnvio('')
  }

  function validar() {
    const novosErros = { itens: [] }
    const quilometragem = Number(formulario.quilometragem)
    const combustiveisPermitidos = obterCombustiveisPermitidos(veiculo?.tipoCombustivel)

    if (!formulario.tipo) novosErros.tipo = 'Selecione o tipo do registro.'
    if (!formulario.data) novosErros.data = 'Informe a data e a hora.'
    if (formulario.tipo === 'ABASTECIMENTO' && !veiculo?.tipoCombustivel) {
      novosErros.abastecimento =
        'Este veículo ainda não possui um tipo de combustível informado. Atualize os dados do veículo antes de registrar um abastecimento.'
    }

    if (formulario.quilometragem === '' || !Number.isInteger(quilometragem) || quilometragem < 0) {
      novosErros.quilometragem = 'Informe uma quilometragem inteira, igual ou maior que zero.'
    } else if (quilometragem < Number(veiculo.quilometragemAtual)) {
      novosErros.quilometragem = 'A quilometragem não pode ser menor que a atual.'
    }

    const alertasJaSelecionados = new Set()
    formulario.itens.forEach((item) => {
      const errosItem = {}
      const quantidade = converterNumeroDecimal(item.quantidade)
      const valorUnitario = converterNumeroDecimal(item.valorUnitario)
      const intervaloKm = inteiroPositivoOuVazio(item.intervaloKm)
      const intervaloMeses = inteiroPositivoOuVazio(item.intervaloMeses)

      if (!item.nomeItem.trim()) {
        errosItem.nomeItem = formulario.tipo === 'ABASTECIMENTO'
          ? 'Selecione o combustível.'
          : 'Informe o nome do item.'
      } else if (
        formulario.tipo === 'ABASTECIMENTO' &&
        !combustiveisPermitidos.includes(item.nomeItem)
      ) {
        errosItem.nomeItem = 'Selecione um combustível compatível com o veículo.'
      }
      if (!Number.isFinite(quantidade) || quantidade <= 0) {
        errosItem.quantidade = 'A quantidade deve ser maior que zero.'
      }
      if (!Number.isFinite(valorUnitario) || valorUnitario < 0) {
        errosItem.valorUnitario = 'O valor unitário deve ser igual ou maior que zero.'
      }
      if (Number.isNaN(intervaloKm)) errosItem.intervaloKm = 'Informe um número inteiro maior que zero.'
      if (Number.isNaN(intervaloMeses)) errosItem.intervaloMeses = 'Informe um número inteiro maior que zero.'

      const possuiAlertaDuplicado = item.alertasResolvidosIds.some((alertaId) => {
        if (alertasJaSelecionados.has(alertaId)) return true
        alertasJaSelecionados.add(alertaId)
        return false
      })
      if (possuiAlertaDuplicado) {
        errosItem.alertasResolvidosIds = 'Um alerta só pode ser associado a um item.'
      } else if (item.alertasResolvidosIds.length > 1) {
        errosItem.alertasResolvidosIds = 'Cada item pode resolver no máximo um alerta.'
      }

      novosErros.itens.push(errosItem)
    })

    setErros(novosErros)
    return (
      !novosErros.tipo &&
      !novosErros.data &&
      !novosErros.quilometragem &&
      !novosErros.abastecimento &&
      novosErros.itens.every((errosItem) => Object.keys(errosItem).length === 0)
    )
  }

  async function enviar(evento) {
    evento.preventDefault()
    if (enviandoRef.current) return

    enviandoRef.current = true
    setEnviando(true)
    setErroEnvio('')

    if (!validar()) {
      enviandoRef.current = false
      setEnviando(false)
      return
    }

    const dados = {
      veiculoId: veiculo.id,
      tipo: formulario.tipo,
      data: formulario.data.length === 16 ? `${formulario.data}:00` : formulario.data,
      quilometragem: Number(formulario.quilometragem),
      observacao: formulario.observacao.trim() || null,
      itens: formulario.itens.map((item) => ({
        nomeItem: item.nomeItem.trim(),
        quantidade: converterNumeroDecimal(item.quantidade),
        valorUnitario: converterNumeroDecimal(item.valorUnitario),
        intervaloKm: tipoPermiteIntervalos(formulario.tipo) ? inteiroPositivoOuVazio(item.intervaloKm) : null,
        intervaloMeses: tipoPermiteIntervalos(formulario.tipo)
          ? inteiroPositivoOuVazio(item.intervaloMeses)
          : null,
        alertasResolvidosIds: item.alertasResolvidosIds,
      })),
    }

    let registro

    try {
      registro = await cadastrarRegistro(dados)
    } catch (falha) {
      enviandoRef.current = false
      setEnviando(false)
      setSalvoComSucesso(false)
      setErroEnvio(mensagemErroCadastro(falha))
      return
    }

    setSalvoComSucesso(true)
    await aoCadastrar(registro)
  }

  function solicitarFechamento() {
    if (!enviandoRef.current) aoFechar()
  }

  const alertasDisponiveis = permiteResolverAlertas(formulario.tipo) ? alertas : []
  const exibirIntervalos = tipoPermiteIntervalos(formulario.tipo)
  const abastecimentoSemCombustivel = formulario.tipo === 'ABASTECIMENTO' && !veiculo?.tipoCombustivel

  return (
    <Dialog
      open={aberto}
      onClose={solicitarFechamento}
      fullWidth
      maxWidth="md"
      fullScreen={telaPequena}
      slotProps={{ paper: { component: 'form', onSubmit: enviar, noValidate: true } }}
    >
      <DialogTitle fontWeight={800}>Registrar serviço</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={3}>
          {erroEnvio && <Alert severity="error">{erroEnvio}</Alert>}

          {abastecimentoSemCombustivel && (
            <Alert severity="warning">
              Este veículo ainda não possui um tipo de combustível informado. Atualize os dados do veículo antes de registrar um abastecimento.
            </Alert>
          )}

          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
              gap: 2,
            }}
          >
            <TextField
              select
              label="Tipo do registro"
              value={formulario.tipo}
              onChange={(evento) => alterarCampo('tipo', evento.target.value)}
              error={Boolean(erros.tipo)}
              helperText={erros.tipo}
              disabled={enviando}
              required
              fullWidth
            >
              {TIPOS_REGISTRO.map((tipo) => (
                <MenuItem key={tipo.valor} value={tipo.valor}>
                  {tipo.rotulo}
                </MenuItem>
              ))}
            </TextField>
            <TextField
              label="Data e hora"
              type="datetime-local"
              value={formulario.data}
              onChange={(evento) => alterarCampo('data', evento.target.value)}
              error={Boolean(erros.data)}
              helperText={erros.data}
              disabled={enviando}
              required
              fullWidth
              slotProps={{ inputLabel: { shrink: true } }}
            />
            <TextField
              label="Quilometragem no momento do serviço"
              type="number"
              value={formulario.quilometragem}
              onChange={(evento) => alterarCampo('quilometragem', evento.target.value)}
              error={Boolean(erros.quilometragem)}
              helperText={erros.quilometragem}
              disabled={enviando}
              required
              fullWidth
              slotProps={{ htmlInput: { min: veiculo?.quilometragemAtual ?? 0, step: 1 } }}
            />
            <TextField
              label="Observações"
              value={formulario.observacao}
              onChange={(evento) => alterarCampo('observacao', evento.target.value)}
              disabled={enviando}
              multiline
              minRows={2}
              fullWidth
              sx={{ gridColumn: { sm: '1 / -1' } }}
            />
          </Box>

          <Stack spacing={2}>
            <Typography component="h2" variant="h6" fontWeight={800}>
              Itens do registro
            </Typography>

            {formulario.itens.map((item, indice) => (
              <RegistroItemForm
                key={item.chave}
                indice={indice}
                item={item}
                erros={erros.itens[indice]}
                alertas={alertasDisponiveis}
                tipoRegistro={formulario.tipo}
                tipoCombustivel={veiculo?.tipoCombustivel}
                exibirIntervalos={exibirIntervalos}
                alertasSelecionadosEmOutrosItens={formulario.itens
                  .filter((outroItem) => outroItem.chave !== item.chave)
                  .flatMap((outroItem) => outroItem.alertasResolvidosIds)}
                podeRemover={formulario.itens.length > 1}
                desabilitado={enviando}
                aoAlterar={alterarItem}
                aoRemover={removerItem}
              />
            ))}

            <Button variant="outlined" onClick={adicionarItem} disabled={enviando} sx={{ alignSelf: 'flex-start' }}>
              + Adicionar item
            </Button>
          </Stack>

          <Box sx={{ textAlign: { xs: 'left', sm: 'right' } }}>
            <Typography variant="body2" color="text.secondary">
              Total estimado
            </Typography>
            <Typography variant="h5" fontWeight={800}>
              {formatarMoeda(totalEstimado)}
            </Typography>
          </Box>
        </Stack>
      </DialogContent>
      <DialogActions sx={{ p: 2 }}>
        <Button onClick={solicitarFechamento} disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" variant="contained" disabled={enviando || salvoComSucesso}>
          {enviando && !salvoComSucesso && <CircularProgress size={18} color="inherit" sx={{ mr: 1 }} />}
          {salvoComSucesso ? 'Salvo' : enviando ? 'Salvando...' : 'Salvar registro'}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
