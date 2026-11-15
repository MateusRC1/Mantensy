import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControl,
  FormHelperText,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  TextField,
  useMediaQuery,
} from '@mui/material'
import { useTheme } from '@mui/material/styles'
import { atualizarVeiculo } from '../../api/veiculos'
import { apresentarTipoCombustivel, TIPOS_COMBUSTIVEL_VEICULO } from '../../utils/formatadores'
import {
  ANO_MINIMO_VEICULO,
  normalizarPlacaVisual,
  obterAnoMaximoVeiculo,
  TAMANHO_MAXIMO_TEXTO_VEICULO,
  validarDadosCadastraisVeiculo,
} from '../../utils/validacoesVeiculo'

const DADOS_VAZIOS = {
  marca: '',
  modelo: '',
  placa: '',
  ano: '',
  tipoCombustivel: '',
}

export default function VeiculoEdicaoDialog({ aberto, veiculo, aoFechar, aoAtualizar }) {
  const [dados, setDados] = useState(DADOS_VAZIOS)
  const [erros, setErros] = useState({})
  const [erroGeral, setErroGeral] = useState('')
  const [enviando, setEnviando] = useState(false)
  const enviandoRef = useRef(false)
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))

  useEffect(() => {
    if (!aberto) return

    setDados({
      marca: veiculo?.marca || '',
      modelo: veiculo?.modelo || '',
      placa: veiculo?.placa || '',
      ano: veiculo?.ano == null ? '' : String(veiculo.ano),
      tipoCombustivel: veiculo?.tipoCombustivel || '',
    })
    setErros({})
    setErroGeral('')
    setEnviando(false)
    enviandoRef.current = false
  }, [aberto, veiculo])

  function alterarCampo(campo, valor) {
    setDados((atuais) => ({ ...atuais, [campo]: valor }))
    setErros((atuais) => ({ ...atuais, [campo]: undefined }))
    setErroGeral('')
  }

  function solicitarFechamento() {
    if (!enviandoRef.current) aoFechar()
  }

  async function enviarFormulario(evento) {
    evento.preventDefault()
    if (enviandoRef.current) return

    const errosValidacao = validarDadosCadastraisVeiculo(dados)
    if (Object.keys(errosValidacao).length > 0) {
      setErros(errosValidacao)
      return
    }

    enviandoRef.current = true
    setEnviando(true)
    setErroGeral('')

    const payload = {
      marca: dados.marca.trim(),
      modelo: dados.modelo.trim(),
      placa: dados.placa.trim(),
      ano: dados.ano === '' ? null : Number(dados.ano),
      tipoCombustivel: dados.tipoCombustivel,
    }

    try {
      const veiculoAtualizado = await atualizarVeiculo(veiculo.id, payload)
      aoAtualizar(veiculoAtualizado)
    } catch (erro) {
      const status = erro.response?.status
      const resposta = erro.response?.data

      if (!erro.response) {
        setErroGeral('Não foi possível conectar ao servidor.')
      } else if (status === 400) {
        setErros(resposta?.campos || {})
        setErroGeral(resposta?.mensagem || 'Verifique os dados informados.')
      } else if (status === 403) {
        setErroGeral('Você não possui permissão para editar este veículo.')
      } else if (status === 404) {
        setErroGeral('Veículo não encontrado.')
      } else if (status === 409) {
        setErroGeral('Já existe um veículo cadastrado com esta placa.')
      } else if (status !== 401) {
        setErroGeral('Não foi possível atualizar o veículo. Tente novamente.')
      }

      enviandoRef.current = false
      setEnviando(false)
    }
  }

  return (
    <Dialog
      open={aberto}
      onClose={solicitarFechamento}
      fullWidth
      maxWidth="sm"
      fullScreen={telaPequena}
      slotProps={{ paper: { component: 'form', onSubmit: enviarFormulario } }}
    >
      <DialogTitle fontWeight={800}>Editar veículo</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.5} sx={{ pt: 1 }}>
          {erroGeral && <Alert severity="error">{erroGeral}</Alert>}

          <TextField
            label="Marca"
            value={dados.marca}
            onChange={(evento) => alterarCampo('marca', evento.target.value)}
            error={Boolean(erros.marca)}
            helperText={erros.marca}
            slotProps={{ htmlInput: { maxLength: TAMANHO_MAXIMO_TEXTO_VEICULO } }}
            autoComplete="off"
            required
            autoFocus
            disabled={enviando}
          />
          <TextField
            label="Modelo"
            value={dados.modelo}
            onChange={(evento) => alterarCampo('modelo', evento.target.value)}
            error={Boolean(erros.modelo)}
            helperText={erros.modelo}
            slotProps={{ htmlInput: { maxLength: TAMANHO_MAXIMO_TEXTO_VEICULO } }}
            autoComplete="off"
            required
            disabled={enviando}
          />
          <TextField
            label="Placa"
            value={dados.placa}
            onChange={(evento) => alterarCampo('placa', normalizarPlacaVisual(evento.target.value))}
            error={Boolean(erros.placa)}
            helperText={erros.placa || 'Padrão antigo ou Mercosul'}
            autoComplete="off"
            required
            disabled={enviando}
          />
          <TextField
            label="Ano"
            type="number"
            value={dados.ano}
            onChange={(evento) => alterarCampo('ano', evento.target.value)}
            error={Boolean(erros.ano)}
            helperText={erros.ano || 'Opcional'}
            slotProps={{
              htmlInput: {
                min: ANO_MINIMO_VEICULO,
                max: obterAnoMaximoVeiculo(),
                step: 1,
              },
            }}
            disabled={enviando}
          />
          <FormControl required error={Boolean(erros.tipoCombustivel)} disabled={enviando}>
            <InputLabel id="edicao-tipo-combustivel-label">Combustível</InputLabel>
            <Select
              labelId="edicao-tipo-combustivel-label"
              id="edicao-tipo-combustivel"
              value={dados.tipoCombustivel}
              label="Combustível"
              onChange={(evento) => alterarCampo('tipoCombustivel', evento.target.value)}
            >
              <MenuItem value="" disabled>
                Selecione o combustível
              </MenuItem>
              {TIPOS_COMBUSTIVEL_VEICULO.map((tipo) => (
                <MenuItem key={tipo} value={tipo}>
                  {apresentarTipoCombustivel(tipo)}
                </MenuItem>
              ))}
            </Select>
            {erros.tipoCombustivel && <FormHelperText>{erros.tipoCombustivel}</FormHelperText>}
          </FormControl>
        </Stack>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={solicitarFechamento} color="inherit" disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" variant="contained" disabled={enviando}>
          {enviando ? <CircularProgress size={22} color="inherit" aria-label="Salvando" /> : 'Salvar alterações'}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
