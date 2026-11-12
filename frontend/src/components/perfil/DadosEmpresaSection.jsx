import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { atualizarMinhaEmpresa, consultarMinhaEmpresa } from '../../api/empresas'
import { cnpjValido, formatarCnpj, normalizarCnpj } from '../../utils/formatadores'

const DADOS_INICIAIS = {
  razaoSocial: '',
  nomeFantasia: '',
  cnpj: '',
  telefone: '',
}

function normalizarResposta(empresa) {
  return {
    razaoSocial: empresa?.razaoSocial || '',
    nomeFantasia: empresa?.nomeFantasia || '',
    cnpj: formatarCnpj(empresa?.cnpj || ''),
    telefone: empresa?.telefone || '',
  }
}

function mensagemErroCarregamento(falha) {
  if (!falha.response) return 'Não foi possível conectar ao servidor para carregar os dados da empresa.'
  if (falha.response.status === 401) return 'Sua sessão expirou. Entre novamente para continuar.'
  if (falha.response.status === 403) return 'Você não possui permissão para consultar estes dados empresariais.'
  if (falha.response.status === 404) {
    return 'Não foi encontrado um cadastro empresarial vinculado à sua conta.'
  }
  return 'Não foi possível carregar os dados da empresa. Tente novamente.'
}

function mensagemErroAtualizacao(falha) {
  if (!falha.response) return 'Não foi possível conectar ao servidor.'

  const { status, data } = falha.response
  const primeiroErro = data?.campos && Object.values(data.campos)[0]

  if (status === 400) return primeiroErro || data?.mensagem || 'Verifique os dados empresariais informados.'
  if (status === 401) return 'Sua sessão expirou. Entre novamente para continuar.'
  if (status === 403) return 'Você não possui permissão para alterar estes dados empresariais.'
  if (status === 404) return 'Não foi encontrado um cadastro empresarial vinculado à sua conta.'
  if (status === 409) return data?.mensagem || 'O CNPJ informado já está cadastrado.'
  return 'Não foi possível atualizar os dados da empresa. Tente novamente.'
}

export default function DadosEmpresaSection({ aoAtualizar }) {
  const [dados, setDados] = useState(DADOS_INICIAIS)
  const [erros, setErros] = useState({})
  const [erroCarregamento, setErroCarregamento] = useState('')
  const [erroEnvio, setErroEnvio] = useState('')
  const [carregando, setCarregando] = useState(true)
  const [salvando, setSalvando] = useState(false)
  const [tentativa, setTentativa] = useState(0)
  const salvandoRef = useRef(false)

  useEffect(() => {
    let ativo = true

    async function carregarDados() {
      setCarregando(true)
      setErroCarregamento('')

      try {
        const empresa = await consultarMinhaEmpresa()
        if (ativo) setDados(normalizarResposta(empresa))
      } catch (falha) {
        if (ativo) {
          setDados(DADOS_INICIAIS)
          setErroCarregamento(mensagemErroCarregamento(falha))
        }
      } finally {
        if (ativo) setCarregando(false)
      }
    }

    carregarDados()
    return () => {
      ativo = false
    }
  }, [tentativa])

  function alterarCampo(campo, valor) {
    const valorTratado = campo === 'cnpj' ? formatarCnpj(valor) : valor
    setDados((atuais) => ({ ...atuais, [campo]: valorTratado }))
    setErros((atuais) => ({ ...atuais, [campo]: undefined }))
    setErroEnvio('')
  }

  async function salvar(evento) {
    evento.preventDefault()
    if (salvandoRef.current) return

    const dadosNormalizados = {
      razaoSocial: dados.razaoSocial.trim(),
      nomeFantasia: dados.nomeFantasia.trim(),
      cnpj: normalizarCnpj(dados.cnpj),
      telefone: dados.telefone.trim(),
    }
    const novosErros = {}
    if (!dadosNormalizados.razaoSocial) novosErros.razaoSocial = 'A razão social é obrigatória.'
    if (!dadosNormalizados.nomeFantasia) novosErros.nomeFantasia = 'O nome fantasia é obrigatório.'
    if (!dadosNormalizados.cnpj) {
      novosErros.cnpj = 'O CNPJ é obrigatório.'
    } else if (!cnpjValido(dadosNormalizados.cnpj)) {
      novosErros.cnpj = 'Informe um CNPJ válido.'
    }
    if (!dadosNormalizados.telefone) novosErros.telefone = 'O telefone é obrigatório.'

    setErros(novosErros)
    setErroEnvio('')
    if (Object.keys(novosErros).length > 0) return

    salvandoRef.current = true
    setSalvando(true)

    try {
      const empresaAtualizada = await atualizarMinhaEmpresa(dadosNormalizados)
      setDados(normalizarResposta(empresaAtualizada))
      aoAtualizar('Dados da empresa atualizados com sucesso.')
    } catch (falha) {
      const campos = falha.response?.data?.campos
      if (campos) setErros((atuais) => ({ ...atuais, ...campos }))
      setErroEnvio(mensagemErroAtualizacao(falha))
    } finally {
      salvandoRef.current = false
      setSalvando(false)
    }
  }

  return (
    <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 4 } }}>
      <Stack spacing={3}>
        <Box>
          <Typography component="h2" variant="h5" fontWeight={800}>
            Dados da empresa
          </Typography>
          <Typography color="text.secondary" sx={{ mt: 0.5 }}>
            Mantenha os dados cadastrais da empresa atualizados.
          </Typography>
        </Box>

        {carregando && (
          <Stack direction="row" spacing={1.5} alignItems="center" aria-label="Carregando dados da empresa">
            <CircularProgress size={24} />
            <Typography color="text.secondary">Carregando dados da empresa...</Typography>
          </Stack>
        )}

        {!carregando && erroCarregamento && (
          <Alert
            severity="error"
            action={
              <Button color="inherit" size="small" onClick={() => setTentativa((atual) => atual + 1)}>
                Tentar novamente
              </Button>
            }
          >
            {erroCarregamento}
          </Alert>
        )}

        {!carregando && !erroCarregamento && (
          <Box component="form" onSubmit={salvar} noValidate>
            <Stack spacing={2.5}>
              {erroEnvio && <Alert severity="error">{erroEnvio}</Alert>}
              <Box
                sx={{
                  display: 'grid',
                  gridTemplateColumns: { xs: 'minmax(0, 1fr)', sm: 'repeat(2, minmax(0, 1fr))' },
                  gap: 2,
                }}
              >
                <TextField
                  label="Razão social"
                  value={dados.razaoSocial}
                  onChange={(evento) => alterarCampo('razaoSocial', evento.target.value)}
                  error={Boolean(erros.razaoSocial)}
                  helperText={erros.razaoSocial}
                  autoComplete="organization"
                  required
                  fullWidth
                  disabled={salvando}
                />
                <TextField
                  label="Nome fantasia"
                  value={dados.nomeFantasia}
                  onChange={(evento) => alterarCampo('nomeFantasia', evento.target.value)}
                  error={Boolean(erros.nomeFantasia)}
                  helperText={erros.nomeFantasia}
                  autoComplete="organization"
                  required
                  fullWidth
                  disabled={salvando}
                />
                <TextField
                  label="CNPJ"
                  value={dados.cnpj}
                  onChange={(evento) => alterarCampo('cnpj', evento.target.value)}
                  error={Boolean(erros.cnpj)}
                  helperText={erros.cnpj}
                  placeholder="00.000.000/0000-00"
                  autoComplete="off"
                  required
                  fullWidth
                  disabled={salvando}
                  slotProps={{ htmlInput: { inputMode: 'numeric', maxLength: 18 } }}
                />
                <TextField
                  label="Telefone"
                  type="tel"
                  value={dados.telefone}
                  onChange={(evento) => alterarCampo('telefone', evento.target.value)}
                  error={Boolean(erros.telefone)}
                  helperText={erros.telefone}
                  autoComplete="tel"
                  required
                  fullWidth
                  disabled={salvando}
                />
              </Box>
              <Button
                type="submit"
                variant="contained"
                disabled={salvando}
                sx={{ alignSelf: { xs: 'stretch', sm: 'flex-start' } }}
              >
                {salvando ? (
                  <CircularProgress size={22} color="inherit" aria-label="Salvando dados da empresa" />
                ) : (
                  'Salvar alterações'
                )}
              </Button>
            </Stack>
          </Box>
        )}
      </Stack>
    </Paper>
  )
}
