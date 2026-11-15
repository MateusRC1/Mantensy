import { useEffect, useState } from 'react'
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
import { cadastrarVeiculo } from '../../api/veiculos'
import { apresentarTipoCombustivel, TIPOS_COMBUSTIVEL_VEICULO } from '../../utils/formatadores'
import {
  ANO_MINIMO_VEICULO,
  normalizarPlacaVisual,
  obterAnoMaximoVeiculo,
  TAMANHO_MAXIMO_TEXTO_VEICULO,
  validarDadosCadastraisVeiculo,
} from '../../utils/validacoesVeiculo'

const DADOS_INICIAIS = {
  placa: '',
  marca: '',
  modelo: '',
  ano: '',
  tipoCombustivel: '',
  quilometragemAtual: '',
}

function validar(dados) {
  const erros = validarDadosCadastraisVeiculo(dados)

  if (dados.quilometragemAtual === '') {
    erros.quilometragemAtual = 'A quilometragem atual é obrigatória.'
  } else {
    const quilometragem = Number(dados.quilometragemAtual)
    if (!Number.isInteger(quilometragem) || quilometragem < 0) {
      erros.quilometragemAtual = 'Informe um número inteiro igual ou maior que zero.'
    }
  }

  return erros
}

export default function VeiculoCadastroDialog({ aberto, aoFechar, aoCadastrar }) {
  const [dados, setDados] = useState(DADOS_INICIAIS)
  const [erros, setErros] = useState({})
  const [erroGeral, setErroGeral] = useState('')
  const [enviando, setEnviando] = useState(false)
  const theme = useTheme()
  const telaPequena = useMediaQuery(theme.breakpoints.down('sm'))

  useEffect(() => {
    if (aberto) {
      setDados(DADOS_INICIAIS)
      setErros({})
      setErroGeral('')
    }
  }, [aberto])

  function alterarCampo(campo, valor) {
    setDados((atuais) => ({ ...atuais, [campo]: valor }))
    setErros((atuais) => ({ ...atuais, [campo]: undefined }))
    setErroGeral('')
  }

  function solicitarFechamento() {
    if (!enviando) aoFechar()
  }

  async function enviarFormulario(evento) {
    evento.preventDefault()
    const errosValidacao = validar(dados)

    if (Object.keys(errosValidacao).length > 0) {
      setErros(errosValidacao)
      return
    }

    setEnviando(true)
    setErroGeral('')

    const payload = {
      placa: dados.placa.trim(),
      marca: dados.marca.trim(),
      modelo: dados.modelo.trim(),
      ano: dados.ano === '' ? null : Number(dados.ano),
      tipoCombustivel: dados.tipoCombustivel,
      quilometragemAtual: Number(dados.quilometragemAtual),
    }

    try {
      const veiculo = await cadastrarVeiculo(payload)
      aoCadastrar(veiculo)
    } catch (erro) {
      const status = erro.response?.status
      const resposta = erro.response?.data

      if (!erro.response) {
        setErroGeral('Não foi possível conectar ao servidor.')
      } else if (status === 400) {
        setErros(resposta?.campos || {})
        setErroGeral(resposta?.mensagem || 'Verifique os dados informados.')
      } else if (status === 409) {
        setErroGeral('Já existe um veículo cadastrado com esta placa.')
      } else if (status === 403) {
        setErroGeral('Você não possui permissão para cadastrar veículos.')
      } else if (status !== 401) {
        setErroGeral('Não foi possível cadastrar o veículo. Tente novamente.')
      }
    } finally {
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
      <DialogTitle fontWeight={800}>Cadastrar novo veículo</DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.5} sx={{ pt: 1 }}>
          {erroGeral && <Alert severity="error">{erroGeral}</Alert>}

          <TextField
            label="Placa"
            value={dados.placa}
            onChange={(evento) => alterarCampo('placa', normalizarPlacaVisual(evento.target.value))}
            error={Boolean(erros.placa)}
            helperText={erros.placa}
            autoComplete="off"
            required
            autoFocus
            disabled={enviando}
          />
          <TextField
            label="Marca"
            value={dados.marca}
            onChange={(evento) => alterarCampo('marca', evento.target.value)}
            error={Boolean(erros.marca)}
            helperText={erros.marca}
            slotProps={{ htmlInput: { maxLength: TAMANHO_MAXIMO_TEXTO_VEICULO } }}
            autoComplete="off"
            required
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
            <InputLabel id="cadastro-tipo-combustivel-label">Combustível</InputLabel>
            <Select
              labelId="cadastro-tipo-combustivel-label"
              id="cadastro-tipo-combustivel"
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
          <TextField
            label="Quilometragem atual"
            type="number"
            value={dados.quilometragemAtual}
            onChange={(evento) => alterarCampo('quilometragemAtual', evento.target.value)}
            error={Boolean(erros.quilometragemAtual)}
            helperText={erros.quilometragemAtual}
            slotProps={{ htmlInput: { min: 0, step: 1 } }}
            required
            disabled={enviando}
          />
        </Stack>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={solicitarFechamento} color="inherit" disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" variant="contained" disabled={enviando}>
          {enviando ? <CircularProgress size={22} color="inherit" aria-label="Cadastrando" /> : 'Cadastrar'}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
