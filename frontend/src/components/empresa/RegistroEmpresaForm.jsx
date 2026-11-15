import { useMemo, useRef, useState } from 'react'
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
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { cadastrarRegistro } from '../../api/registros'
import { obterCombustiveisPermitidos } from '../../constants/produtosRegistro'
import { formatarMoeda } from '../../utils/formatadores'
import RegistroItemForm, { tipoPermiteIntervalos } from '../registros/RegistroItemForm'

const TIPOS_REGISTRO = [
  { valor: 'MANUTENCAO', rotulo: 'Manutenção' },
  { valor: 'TROCA_OLEO', rotulo: 'Troca de óleo' },
  { valor: 'ABASTECIMENTO', rotulo: 'Abastecimento' },
]

const MENSAGEM_AUTORIZACAO_INDISPONIVEL =
  'O código de autorização expirou ou não está mais disponível. Solicite um novo código ao proprietário.'

let proximaChaveItem = 0

function criarItem() {
  proximaChaveItem += 1
  return {
    chave: proximaChaveItem,
    nomeItem: '',
    quantidade: '',
    valorUnitario: '',
    intervaloKm: '',
    intervaloMeses: '',
    alertasResolvidosIds: [],
  }
}

function obterDataHoraLocalAtual() {
  const agora = new Date()
  const dataLocal = new Date(agora.getTime() - agora.getTimezoneOffset() * 60_000)
  return dataLocal.toISOString().slice(0, 16)
}

function criarFormularioInicial() {
  return {
    tipo: 'MANUTENCAO',
    data: obterDataHoraLocalAtual(),
    quilometragem: '',
    observacao: '',
    itens: [criarItem()],
  }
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

function erroDeAutorizacao(falha) {
  const mensagem = falha.response?.data?.mensagem
  return falha.response?.status === 400 && mensagem === 'Código de autorização inválido ou expirado.'
}

function mensagemErroEnvio(falha) {
  if (!falha.response) return 'Não foi possível enviar o registro.'
  if (falha.response.status === 403) return 'Você não possui permissão para enviar este registro.'
  if (falha.response.status === 404) return 'Não foi possível localizar os dados necessários para o envio.'

  if ([400, 409].includes(falha.response.status)) {
    const resposta = falha.response.data
    const primeiroErroDeCampo = resposta?.campos && Object.values(resposta.campos)[0]
    return primeiroErroDeCampo || resposta?.mensagem || 'Verifique os dados informados.'
  }

  return falha.response.status === 401 ? '' : 'Não foi possível enviar o registro.'
}

export default function RegistroEmpresaForm({
  codigoAutorizacao,
  veiculo,
  aoEnviar,
  aoInvalidarAutorizacao,
  aoAlterarProcessamento,
}) {
  const [formulario, setFormulario] = useState(criarFormularioInicial)
  const [erros, setErros] = useState({ itens: {} })
  const [erroEnvio, setErroEnvio] = useState('')
  const [confirmacaoAberta, setConfirmacaoAberta] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [enviadoComSucesso, setEnviadoComSucesso] = useState(false)
  const enviandoRef = useRef(false)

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
            intervaloKm: tipoPermiteIntervalos(valor) ? item.intervaloKm : '',
            intervaloMeses: tipoPermiteIntervalos(valor) ? item.intervaloMeses : '',
          })),
        }
      }
      return { ...atual, [campo]: valor }
    })
    setErros((atual) => (campo === 'tipo' ? { itens: {} } : { ...atual, [campo]: '' }))
    setErroEnvio('')
  }

  function alterarItem(chave, campo, valor) {
    setFormulario((atual) => ({
      ...atual,
      itens: atual.itens.map((item) => (item.chave === chave ? { ...item, [campo]: valor } : item)),
    }))
    setErros((atual) => ({
      ...atual,
      itens: {
        ...atual.itens,
        [chave]: { ...atual.itens?.[chave], [campo]: '' },
      },
    }))
    setErroEnvio('')
  }

  function adicionarItem() {
    setFormulario((atual) => ({ ...atual, itens: [...atual.itens, criarItem()] }))
    setErroEnvio('')
  }

  function removerItem(chave) {
    setFormulario((atual) => ({ ...atual, itens: atual.itens.filter((item) => item.chave !== chave) }))
    setErros((atual) => {
      const novosErrosItens = { ...atual.itens }
      delete novosErrosItens[chave]
      return { ...atual, itens: novosErrosItens }
    })
    setErroEnvio('')
  }

  function validarFormulario() {
    const novosErros = { itens: {} }
    const quilometragem = Number(formulario.quilometragem)
    const combustiveisPermitidos = obterCombustiveisPermitidos(veiculo?.tipoCombustivel)

    if (!formulario.tipo) novosErros.tipo = 'Selecione o tipo do registro.'
    if (!formulario.data) novosErros.data = 'Informe a data e a hora.'
    if (formulario.tipo === 'ABASTECIMENTO' && !veiculo?.tipoCombustivel) {
      novosErros.abastecimento =
        'O proprietário precisa informar o tipo de combustível do veículo antes que um abastecimento possa ser registrado.'
    }
    if (formulario.quilometragem === '' || !Number.isInteger(quilometragem) || quilometragem < 0) {
      novosErros.quilometragem = 'Informe uma quilometragem inteira, igual ou maior que zero.'
    }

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
      if (Number.isNaN(intervaloMeses)) {
        errosItem.intervaloMeses = 'Informe um número inteiro maior que zero.'
      }

      novosErros.itens[item.chave] = errosItem
    })

    setErros(novosErros)
    return (
      !novosErros.tipo &&
      !novosErros.data &&
      !novosErros.quilometragem &&
      !novosErros.abastecimento &&
      Object.values(novosErros.itens).every((errosItem) => Object.keys(errosItem).length === 0)
    )
  }

  function solicitarConfirmacao(evento) {
    evento.preventDefault()
    if (enviandoRef.current || enviadoComSucesso) return
    setErroEnvio('')
    if (validarFormulario()) setConfirmacaoAberta(true)
  }

  const abastecimentoSemCombustivel = formulario.tipo === 'ABASTECIMENTO' && !veiculo?.tipoCombustivel

  function fecharConfirmacao() {
    if (!enviandoRef.current) setConfirmacaoAberta(false)
  }

  async function confirmarEnvio() {
    if (enviandoRef.current || enviadoComSucesso) return
    enviandoRef.current = true
    setEnviando(true)
    setErroEnvio('')
    aoAlterarProcessamento(true)

    const dados = {
      codigoAutorizacao,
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
      })),
    }

    let registro

    try {
      registro = await cadastrarRegistro(dados)
    } catch (falha) {
      enviandoRef.current = false
      setEnviando(false)
      setEnviadoComSucesso(false)
      setConfirmacaoAberta(false)
      aoAlterarProcessamento(false)

      if (erroDeAutorizacao(falha)) {
        aoInvalidarAutorizacao(MENSAGEM_AUTORIZACAO_INDISPONIVEL)
        return
      }

      setErroEnvio(mensagemErroEnvio(falha))
      return
    }

    setEnviadoComSucesso(true)
    await aoEnviar(registro)
  }

  return (
    <>
      <Paper component="form" onSubmit={solicitarConfirmacao} variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
        <Stack spacing={3}>
          <Box>
            <Typography component="h2" variant="h5" fontWeight={800}>
              Dados do serviço
            </Typography>
            <Typography color="text.secondary" sx={{ mt: 0.5 }}>
              O registro será enviado ao proprietário e dependerá de aprovação.
            </Typography>
          </Box>

          {erroEnvio && <Alert severity="error">{erroEnvio}</Alert>}

          {abastecimentoSemCombustivel && (
            <Alert severity="warning">
              O proprietário precisa informar o tipo de combustível do veículo antes que um abastecimento possa ser registrado.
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
              slotProps={{ htmlInput: { min: 0, step: 1 } }}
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
                erros={erros.itens?.[item.chave]}
                alertas={[]}
                tipoRegistro={formulario.tipo}
                tipoCombustivel={veiculo?.tipoCombustivel}
                exibirIntervalos={tipoPermiteIntervalos(formulario.tipo)}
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

          <Button type="submit" variant="contained" size="large" disabled={enviando || enviadoComSucesso}>
            {enviando && <CircularProgress size={20} color="inherit" sx={{ mr: 1 }} />}
            {enviadoComSucesso ? 'Enviado' : enviando ? 'Enviando...' : 'Enviar ao proprietário'}
          </Button>
        </Stack>
      </Paper>

      <Dialog open={confirmacaoAberta} onClose={fecharConfirmacao} fullWidth maxWidth="xs">
        <DialogTitle fontWeight={800}>Enviar registro para aprovação?</DialogTitle>
        <DialogContent>
          <Typography color="text.secondary">
            O proprietário poderá revisar os dados antes de incorporá-los ao histórico oficial do veículo.
          </Typography>
        </DialogContent>
        <DialogActions sx={{ p: 2 }}>
          <Button onClick={fecharConfirmacao} disabled={enviando}>
            Cancelar
          </Button>
          <Button variant="contained" onClick={confirmarEnvio} disabled={enviando || enviadoComSucesso}>
            {enviando && <CircularProgress size={18} color="inherit" sx={{ mr: 1 }} />}
            {enviadoComSucesso ? 'Enviado' : enviando ? 'Enviando...' : 'Enviar'}
          </Button>
        </DialogActions>
      </Dialog>
    </>
  )
}
