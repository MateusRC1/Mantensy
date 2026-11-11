import { useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  ButtonBase,
  CircularProgress,
  Container,
  Divider,
  Link as MuiLink,
  Paper,
  Stack,
  SvgIcon,
  TextField,
  Typography,
} from '@mui/material'
import { Link as RouterLink, useNavigate } from 'react-router-dom'
import { cadastrarUsuario } from '../api/cadastros'
import logoMantensy from '../assets/brand/logo.png'

const CAMPOS_EMPRESA = ['razaoSocial', 'nomeFantasia', 'cnpj', 'telefone']

const FORMULARIO_INICIAL = {
  tipoUsuario: 'PROPRIETARIO',
  nome: '',
  email: '',
  senha: '',
  confirmacaoSenha: '',
  razaoSocial: '',
  nomeFantasia: '',
  cnpj: '',
  telefone: '',
}

function IconeProprietario() {
  return (
    <SvgIcon fontSize="large">
      <path d="M12 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10Zm0 2c-5 0-9 2.5-9 5.5V22h18v-2.5C21 16.5 17 14 12 14Z" />
    </SvgIcon>
  )
}

function IconeEmpresa() {
  return (
    <SvgIcon fontSize="large">
      <path d="M3 21V3h10v4h8v14h-7v-4h-2v4H3Zm3-3h2v-2H6v2Zm0-4h2v-2H6v2Zm0-4h2V8H6v2Zm0-4h2V4H6v2Zm4 8h2v-2h-2v2Zm0-4h2V8h-2v2Zm0-4h2V4h-2v2Zm5 11h2v-2h-2v2Zm0-4h2v-2h-2v2Z" />
    </SvgIcon>
  )
}

function formatarCnpj(valor) {
  const digitos = valor.replace(/\D/g, '').slice(0, 14)

  if (digitos.length <= 2) return digitos
  if (digitos.length <= 5) return `${digitos.slice(0, 2)}.${digitos.slice(2)}`
  if (digitos.length <= 8) {
    return `${digitos.slice(0, 2)}.${digitos.slice(2, 5)}.${digitos.slice(5)}`
  }
  if (digitos.length <= 12) {
    return `${digitos.slice(0, 2)}.${digitos.slice(2, 5)}.${digitos.slice(5, 8)}/${digitos.slice(8)}`
  }

  return `${digitos.slice(0, 2)}.${digitos.slice(2, 5)}.${digitos.slice(5, 8)}/${digitos.slice(8, 12)}-${digitos.slice(12)}`
}

function validarFormulario(formulario) {
  const erros = {}

  if (!formulario.nome.trim()) erros.nome = 'O nome do responsável é obrigatório.'

  if (!formulario.email.trim()) {
    erros.email = 'O e-mail é obrigatório.'
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formulario.email.trim())) {
    erros.email = 'Informe um e-mail válido.'
  }

  if (!formulario.senha) {
    erros.senha = 'A senha é obrigatória.'
  } else if (formulario.senha.length < 6) {
    erros.senha = 'A senha deve possuir pelo menos 6 caracteres.'
  }

  if (!formulario.confirmacaoSenha) {
    erros.confirmacaoSenha = 'A confirmação da senha é obrigatória.'
  } else if (formulario.senha !== formulario.confirmacaoSenha) {
    erros.confirmacaoSenha = 'A confirmação deve ser igual à senha.'
  }

  if (formulario.tipoUsuario === 'EMPRESA') {
    if (!formulario.razaoSocial.trim()) erros.razaoSocial = 'A razão social é obrigatória.'
    if (!formulario.nomeFantasia.trim()) erros.nomeFantasia = 'O nome fantasia é obrigatório.'

    const cnpj = formulario.cnpj.replace(/\D/g, '')
    if (!cnpj) {
      erros.cnpj = 'O CNPJ é obrigatório.'
    } else if (cnpj.length !== 14) {
      erros.cnpj = 'Informe os 14 dígitos do CNPJ.'
    }

    if (!formulario.telefone.trim()) erros.telefone = 'O telefone é obrigatório.'
  }

  return erros
}

function obterMensagemErro(falha) {
  if (!falha.response) return 'Não foi possível conectar ao servidor.'

  const { status, data } = falha.response
  const primeiroErroDeCampo = data?.campos && Object.values(data.campos)[0]

  if (status === 400) {
    return primeiroErroDeCampo || data?.mensagem || 'Verifique os dados informados.'
  }

  if (status === 409) {
    return data?.mensagem || 'O e-mail ou CNPJ informado já está cadastrado.'
  }

  return 'Não foi possível criar sua conta. Tente novamente.'
}

function OpcaoTipoConta({ selecionada, icone, titulo, descricao, aoSelecionar }) {
  return (
    <Paper
      component={ButtonBase}
      type="button"
      onClick={aoSelecionar}
      aria-pressed={selecionada}
      variant="outlined"
      sx={{
        width: '100%',
        p: 2,
        textAlign: 'left',
        justifyContent: 'flex-start',
        alignItems: 'stretch',
        borderWidth: 2,
        borderColor: selecionada ? 'primary.main' : 'divider',
        bgcolor: selecionada ? 'action.selected' : 'background.paper',
        transition: (theme) => theme.transitions.create(['border-color', 'background-color']),
        '&:hover': { borderColor: 'primary.main' },
        '&:focus-visible': { outline: '3px solid', outlineColor: 'primary.light', outlineOffset: 2 },
      }}
    >
      <Stack direction="row" spacing={1.75} alignItems="flex-start">
        <Box
          sx={{
            display: 'grid',
            placeItems: 'center',
            flexShrink: 0,
            width: 48,
            height: 48,
            borderRadius: 2,
            color: selecionada ? 'primary.contrastText' : 'primary.main',
            bgcolor: selecionada ? 'primary.main' : 'action.hover',
          }}
        >
          {icone}
        </Box>
        <Box sx={{ minWidth: 0 }}>
          <Typography component="span" fontWeight={800} display="block">
            {titulo}
          </Typography>
          <Typography component="span" variant="body2" color="text.secondary" display="block" sx={{ mt: 0.25 }}>
            {descricao}
          </Typography>
          {selecionada && (
            <Typography component="span" variant="caption" color="primary.main" fontWeight={800} display="block" sx={{ mt: 0.75 }}>
              Opção selecionada
            </Typography>
          )}
        </Box>
      </Stack>
    </Paper>
  )
}

export default function CadastroPage() {
  const [formulario, setFormulario] = useState(FORMULARIO_INICIAL)
  const [erros, setErros] = useState({})
  const [erroEnvio, setErroEnvio] = useState('')
  const [enviando, setEnviando] = useState(false)
  const enviandoRef = useRef(false)
  const navigate = useNavigate()

  function alterarCampo(campo, valor) {
    const valorTratado = campo === 'cnpj' ? formatarCnpj(valor) : valor
    setFormulario((atual) => ({ ...atual, [campo]: valorTratado }))
    setErros((atuais) => ({ ...atuais, [campo]: undefined }))
    setErroEnvio('')
  }

  function selecionarTipo(tipoUsuario) {
    if (tipoUsuario === formulario.tipoUsuario || enviandoRef.current) return

    setFormulario((atual) => ({
      ...atual,
      tipoUsuario,
      razaoSocial: '',
      nomeFantasia: '',
      cnpj: '',
      telefone: '',
    }))
    setErros((atuais) => {
      const novosErros = { ...atuais }
      CAMPOS_EMPRESA.forEach((campo) => delete novosErros[campo])
      return novosErros
    })
    setErroEnvio('')
  }

  async function enviarFormulario(evento) {
    evento.preventDefault()
    if (enviandoRef.current) return

    enviandoRef.current = true
    setEnviando(true)
    setErroEnvio('')

    const errosValidacao = validarFormulario(formulario)
    if (Object.keys(errosValidacao).length > 0) {
      setErros(errosValidacao)
      enviandoRef.current = false
      setEnviando(false)
      return
    }

    const dadosComuns = {
      nome: formulario.nome.trim(),
      email: formulario.email.trim(),
      senha: formulario.senha,
      confirmacaoSenha: formulario.confirmacaoSenha,
      tipoUsuario: formulario.tipoUsuario,
    }

    const payload = formulario.tipoUsuario === 'EMPRESA'
      ? {
          ...dadosComuns,
          razaoSocial: formulario.razaoSocial.trim(),
          nomeFantasia: formulario.nomeFantasia.trim(),
          cnpj: formulario.cnpj,
          telefone: formulario.telefone.trim(),
        }
      : dadosComuns

    try {
      await cadastrarUsuario(payload)
      navigate('/login', {
        replace: true,
        state: {
          mensagemCadastro: 'Cadastro realizado com sucesso! Agora você já pode acessar sua conta.',
        },
      })
    } catch (falha) {
      const camposBackend = falha.response?.data?.campos
      if (camposBackend) {
        const errosReconhecidos = Object.fromEntries(
          Object.entries(camposBackend).filter(([campo]) => campo in FORMULARIO_INICIAL),
        )
        setErros((atuais) => ({ ...atuais, ...errosReconhecidos }))
      }

      setErroEnvio(obterMensagemErro(falha))
      enviandoRef.current = false
      setEnviando(false)
    }
  }

  const cadastroEmpresa = formulario.tipoUsuario === 'EMPRESA'

  return (
    <Box
      component="main"
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: { xs: 'stretch', md: 'center' },
        py: { xs: 2, sm: 4, md: 6 },
        background: 'linear-gradient(145deg, #f7f9fc 0%, #e9f0ff 100%)',
      }}
    >
      <Container maxWidth="md" sx={{ my: 'auto' }}>
        <Paper elevation={0} sx={{ p: { xs: 2.5, sm: 4, md: 5 }, border: 1, borderColor: 'divider' }}>
          <Stack spacing={{ xs: 3, sm: 3.5 }}>
            <Box
              sx={{
                position: 'relative',
                width: '100%',
                maxWidth: 330,
                height: { xs: 74, sm: 88 },
                mx: 'auto',
                overflow: 'hidden',
              }}
            >
              <Box
                component="img"
                src={logoMantensy}
                alt="Mantensy — Gestão de Manutenção Veicular"
                sx={{ position: 'absolute', top: '50%', width: '100%', transform: 'translateY(-50%)' }}
              />
            </Box>

            <Box textAlign="center">
              <Typography component="h1" variant="h4" fontWeight={800} gutterBottom>
                Crie sua conta
              </Typography>
              <Typography color="text.secondary">
                Escolha o tipo de conta e informe seus dados para começar.
              </Typography>
            </Box>

            <Box component="form" onSubmit={enviarFormulario} noValidate>
              <Stack spacing={3}>
                {erroEnvio && <Alert severity="error">{erroEnvio}</Alert>}

                <Box component="fieldset" sx={{ p: 0, m: 0, border: 0, minWidth: 0 }} disabled={enviando}>
                  <Typography component="legend" fontWeight={800} sx={{ mb: 1.5 }}>
                    Tipo de conta
                  </Typography>
                  <Box
                    sx={{
                      display: 'grid',
                      gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
                      gap: 2,
                    }}
                  >
                    <OpcaoTipoConta
                      selecionada={formulario.tipoUsuario === 'PROPRIETARIO'}
                      icone={<IconeProprietario />}
                      titulo="PROPRIETÁRIO"
                      descricao="Gerencie seus veículos, manutenções e alertas."
                      aoSelecionar={() => selecionarTipo('PROPRIETARIO')}
                    />
                    <OpcaoTipoConta
                      selecionada={formulario.tipoUsuario === 'EMPRESA'}
                      icone={<IconeEmpresa />}
                      titulo="EMPRESA"
                      descricao="Envie registros de manutenção aos proprietários."
                      aoSelecionar={() => selecionarTipo('EMPRESA')}
                    />
                  </Box>
                </Box>

                <Divider />

                <Box>
                  <Typography component="h2" variant="h6" fontWeight={800} sx={{ mb: 2 }}>
                    Dados de acesso
                  </Typography>
                  <Box
                    sx={{
                      display: 'grid',
                      gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
                      gap: 2,
                    }}
                  >
                    <TextField
                      label="Nome do responsável"
                      name="nome"
                      value={formulario.nome}
                      onChange={(evento) => alterarCampo('nome', evento.target.value)}
                      error={Boolean(erros.nome)}
                      helperText={erros.nome}
                      autoComplete="name"
                      autoFocus
                      required
                      fullWidth
                      disabled={enviando}
                    />
                    <TextField
                      label="E-mail"
                      name="email"
                      type="email"
                      value={formulario.email}
                      onChange={(evento) => alterarCampo('email', evento.target.value)}
                      error={Boolean(erros.email)}
                      helperText={erros.email}
                      autoComplete="email"
                      required
                      fullWidth
                      disabled={enviando}
                    />
                    <TextField
                      label="Senha"
                      name="senha"
                      type="password"
                      value={formulario.senha}
                      onChange={(evento) => alterarCampo('senha', evento.target.value)}
                      error={Boolean(erros.senha)}
                      helperText={erros.senha || 'Mínimo de 6 caracteres'}
                      autoComplete="new-password"
                      required
                      fullWidth
                      disabled={enviando}
                    />
                    <TextField
                      label="Confirmar senha"
                      name="confirmacaoSenha"
                      type="password"
                      value={formulario.confirmacaoSenha}
                      onChange={(evento) => alterarCampo('confirmacaoSenha', evento.target.value)}
                      error={Boolean(erros.confirmacaoSenha)}
                      helperText={erros.confirmacaoSenha}
                      autoComplete="new-password"
                      required
                      fullWidth
                      disabled={enviando}
                    />
                  </Box>
                </Box>

                {cadastroEmpresa && (
                  <>
                    <Divider />
                    <Box>
                      <Typography component="h2" variant="h6" fontWeight={800} sx={{ mb: 2 }}>
                        Dados da empresa
                      </Typography>
                      <Box
                        sx={{
                          display: 'grid',
                          gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
                          gap: 2,
                        }}
                      >
                        <TextField
                          label="Razão social"
                          name="razaoSocial"
                          value={formulario.razaoSocial}
                          onChange={(evento) => alterarCampo('razaoSocial', evento.target.value)}
                          error={Boolean(erros.razaoSocial)}
                          helperText={erros.razaoSocial}
                          autoComplete="organization"
                          required
                          fullWidth
                          disabled={enviando}
                        />
                        <TextField
                          label="Nome fantasia"
                          name="nomeFantasia"
                          value={formulario.nomeFantasia}
                          onChange={(evento) => alterarCampo('nomeFantasia', evento.target.value)}
                          error={Boolean(erros.nomeFantasia)}
                          helperText={erros.nomeFantasia}
                          autoComplete="organization"
                          required
                          fullWidth
                          disabled={enviando}
                        />
                        <TextField
                          label="CNPJ"
                          name="cnpj"
                          value={formulario.cnpj}
                          onChange={(evento) => alterarCampo('cnpj', evento.target.value)}
                          error={Boolean(erros.cnpj)}
                          helperText={erros.cnpj}
                          placeholder="00.000.000/0000-00"
                          autoComplete="off"
                          required
                          fullWidth
                          disabled={enviando}
                          slotProps={{ htmlInput: { inputMode: 'numeric', maxLength: 18 } }}
                        />
                        <TextField
                          label="Telefone"
                          name="telefone"
                          type="tel"
                          value={formulario.telefone}
                          onChange={(evento) => alterarCampo('telefone', evento.target.value)}
                          error={Boolean(erros.telefone)}
                          helperText={erros.telefone}
                          autoComplete="tel"
                          required
                          fullWidth
                          disabled={enviando}
                        />
                      </Box>
                    </Box>
                  </>
                )}

                <Button type="submit" variant="contained" size="large" disabled={enviando} fullWidth>
                  {enviando ? (
                    <CircularProgress size={24} color="inherit" aria-label="Criando conta" />
                  ) : (
                    'Criar conta'
                  )}
                </Button>
              </Stack>
            </Box>

            <Typography textAlign="center" color="text.secondary">
              Já possui uma conta?{' '}
              <MuiLink component={RouterLink} to="/login" fontWeight={700} underline="hover">
                Entrar
              </MuiLink>
            </Typography>
          </Stack>
        </Paper>
      </Container>
    </Box>
  )
}
