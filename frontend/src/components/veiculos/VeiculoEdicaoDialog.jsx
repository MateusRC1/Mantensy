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
import { atualizarVeiculo, enviarFotoVeiculo } from '../../api/veiculos'
import { apresentarTipoCombustivel, TIPOS_COMBUSTIVEL_VEICULO } from '../../utils/formatadores'
import {
  ANO_MINIMO_VEICULO,
  normalizarPlacaVisual,
  obterAnoMaximoVeiculo,
  TAMANHO_MAXIMO_TEXTO_VEICULO,
  validarDadosCadastraisVeiculo,
} from '../../utils/validacoesVeiculo'
import { obterMensagemErroFoto, validarArquivoFotoVeiculo } from '../../utils/fotoVeiculo'
import SeletorFotoVeiculo from './SeletorFotoVeiculo'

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
  const [erroFoto, setErroFoto] = useState('')
  const [arquivoFoto, setArquivoFoto] = useState(null)
  const [veiculoAtualizadoSalvo, setVeiculoAtualizadoSalvo] = useState(null)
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
    setErroFoto('')
    setArquivoFoto(null)
    setVeiculoAtualizadoSalvo(null)
    setEnviando(false)
    enviandoRef.current = false
  }, [aberto, veiculo?.id])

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

    if (veiculoAtualizadoSalvo) {
      if (!arquivoFoto) {
        aoAtualizar(veiculoAtualizadoSalvo, {
          mensagem: 'Veículo atualizado sem alterar a foto.',
        })
        return
      }

      const erroArquivo = validarArquivoFotoVeiculo(arquivoFoto)
      if (erroArquivo) {
        setErroFoto(erroArquivo)
        return
      }

      enviandoRef.current = true
      setEnviando(true)
      setErroFoto('')
      try {
        await enviarFotoVeiculo(veiculo.id, arquivoFoto)
        aoAtualizar({ ...veiculoAtualizadoSalvo, possuiFoto: true }, {
          mensagem: 'Veículo e foto atualizados com sucesso.',
          fotoAtualizada: true,
        })
      } catch (falha) {
        setErroFoto(obterMensagemErroFoto(falha))
      } finally {
        enviandoRef.current = false
        setEnviando(false)
      }
      return
    }

    const errosValidacao = validarDadosCadastraisVeiculo(dados)
    if (Object.keys(errosValidacao).length > 0) {
      setErros(errosValidacao)
      return
    }

    enviandoRef.current = true
    setEnviando(true)
    setErroGeral('')
    setErroFoto('')

    const payload = {
      marca: dados.marca.trim(),
      modelo: dados.modelo.trim(),
      placa: dados.placa.trim(),
      ano: dados.ano === '' ? null : Number(dados.ano),
      tipoCombustivel: dados.tipoCombustivel,
    }

    try {
      const veiculoAtualizado = await atualizarVeiculo(veiculo.id, payload)
      if (!arquivoFoto) {
        aoAtualizar(veiculoAtualizado)
        return
      }

      try {
        await enviarFotoVeiculo(veiculo.id, arquivoFoto)
        aoAtualizar({ ...veiculoAtualizado, possuiFoto: true }, {
          mensagem: 'Veículo e foto atualizados com sucesso.',
          fotoAtualizada: true,
        })
      } catch (falhaFoto) {
        setVeiculoAtualizadoSalvo(veiculoAtualizado)
        setErroFoto(
          `Os dados do veículo foram atualizados, mas a foto não foi enviada. ${obterMensagemErroFoto(falhaFoto)}`,
        )
        aoAtualizar(veiculoAtualizado, {
          manterAberto: true,
          mensagem: 'Dados atualizados, mas a foto não foi enviada.',
        })
      }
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
    } finally {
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
      <DialogTitle fontWeight={800}>
        {veiculoAtualizadoSalvo ? 'Dados salvos — concluir foto' : 'Editar veículo'}
      </DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2.5} sx={{ pt: 1 }}>
          {erroGeral && <Alert severity="error">{erroGeral}</Alert>}
          {erroFoto && <Alert severity={veiculoAtualizadoSalvo ? 'warning' : 'error'}>{erroFoto}</Alert>}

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
            disabled={enviando || Boolean(veiculoAtualizadoSalvo)}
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
            disabled={enviando || Boolean(veiculoAtualizadoSalvo)}
          />
          <TextField
            label="Placa"
            value={dados.placa}
            onChange={(evento) => alterarCampo('placa', normalizarPlacaVisual(evento.target.value))}
            error={Boolean(erros.placa)}
            helperText={erros.placa || 'Padrão antigo ou Mercosul'}
            autoComplete="off"
            required
            disabled={enviando || Boolean(veiculoAtualizadoSalvo)}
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
            disabled={enviando || Boolean(veiculoAtualizadoSalvo)}
          />
          <FormControl
            required
            error={Boolean(erros.tipoCombustivel)}
            disabled={enviando || Boolean(veiculoAtualizadoSalvo)}
          >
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

          <SeletorFotoVeiculo
            arquivo={arquivoFoto}
            aoSelecionar={(arquivo) => {
              setArquivoFoto(arquivo)
              setErroFoto('')
            }}
            desabilitado={enviando}
          />
        </Stack>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={solicitarFechamento} color="inherit" disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" variant="contained" disabled={enviando}>
          {enviando ? (
            <CircularProgress size={22} color="inherit" aria-label="Salvando" />
          ) : veiculoAtualizadoSalvo ? (
            arquivoFoto ? 'Tentar enviar foto novamente' : 'Concluir sem alterar foto'
          ) : 'Salvar alterações'}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
