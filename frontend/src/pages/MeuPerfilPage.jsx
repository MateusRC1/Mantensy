import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Container,
  Divider,
  IconButton,
  InputAdornment,
  Paper,
  Snackbar,
  Stack,
  SvgIcon,
  TextField,
  Typography,
} from '@mui/material'
import { alterarSenha as alterarSenhaApi, atualizarEmail, atualizarNome } from '../api/usuarios'
import DadosEmpresaSection from '../components/perfil/DadosEmpresaSection'
import TelegramSection from '../components/perfil/TelegramSection'
import { useAuth } from '../contexts/AuthContext'

const TAMANHO_MAXIMO_NOME = 255

const SENHAS_INICIAIS = {
  senhaAtual: '',
  novaSenha: '',
  confirmacaoNovaSenha: '',
}

function IconeVisibilidade({ visivel }) {
  return (
    <SvgIcon fontSize="small">
      {visivel ? (
        <path d="M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5C21.27 7.61 17 4.5 12 4.5Zm0 12.5a5 5 0 1 1 0-10 5 5 0 0 1 0 10Zm0-8a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z" />
      ) : (
        <path d="m2.1 3.51 2.36 2.36A11.8 11.8 0 0 0 1 12c1.73 4.39 6 7.5 11 7.5 1.84 0 3.57-.42 5.08-1.16l3.31 3.31 1.27-1.27L3.37 2.24 2.1 3.51ZM12 17a5 5 0 0 1-5-5c0-.68.14-1.33.39-1.92l1.53 1.53A3 3 0 0 0 12.39 15l1.53 1.53c-.59.3-1.24.47-1.92.47Zm10.9-5a11.8 11.8 0 0 0-8.44-7.13l-2.1 2.1A5 5 0 0 1 17 11.61l3.22 3.22A11.8 11.8 0 0 0 22.9 12Z" />
      )}
    </SvgIcon>
  )
}

function CampoSenha({ label, value, onChange, error, helperText, autoComplete, disabled }) {
  const [visivel, setVisivel] = useState(false)

  return (
    <TextField
      label={label}
      type={visivel ? 'text' : 'password'}
      value={value}
      onChange={onChange}
      error={Boolean(error)}
      helperText={error || helperText}
      autoComplete={autoComplete}
      required
      fullWidth
      disabled={disabled}
      slotProps={{
        input: {
          endAdornment: (
            <InputAdornment position="end">
              <IconButton
                edge="end"
                onClick={() => setVisivel((atual) => !atual)}
                onMouseDown={(evento) => evento.preventDefault()}
                aria-label={visivel ? `Ocultar ${label.toLowerCase()}` : `Mostrar ${label.toLowerCase()}`}
                disabled={disabled}
              >
                <IconeVisibilidade visivel={visivel} />
              </IconButton>
            </InputAdornment>
          ),
        },
      }}
    />
  )
}

function obterMensagemErro(falha, mensagemPadrao) {
  if (!falha.response) return 'Não foi possível conectar ao servidor.'

  const { status, data } = falha.response
  const primeiroErro = data?.campos && Object.values(data.campos)[0]

  if (status === 400) return primeiroErro || data?.mensagem || 'Verifique os dados informados.'
  if (status === 401) return 'Sua sessão expirou. Entre novamente para continuar.'
  if (status === 409) return data?.mensagem || 'O e-mail informado já está cadastrado.'
  return mensagemPadrao
}

function nomeTipoUsuario(tipoUsuario) {
  return tipoUsuario === 'EMPRESA' ? 'Empresa' : 'Proprietário'
}

export default function MeuPerfilPage() {
  const { usuario, atualizarUsuario } = useAuth()
  const [nome, setNome] = useState(usuario?.nome || '')
  const [email, setEmail] = useState(usuario?.emailPendente || '')
  const [senhaEmail, setSenhaEmail] = useState('')
  const [senhas, setSenhas] = useState(SENHAS_INICIAIS)
  const [errosNome, setErrosNome] = useState({})
  const [errosEmail, setErrosEmail] = useState({})
  const [errosSenha, setErrosSenha] = useState({})
  const [erroEnvioNome, setErroEnvioNome] = useState('')
  const [erroEnvioEmail, setErroEnvioEmail] = useState('')
  const [erroEnvioSenha, setErroEnvioSenha] = useState('')
  const [salvandoNome, setSalvandoNome] = useState(false)
  const [salvandoEmail, setSalvandoEmail] = useState(false)
  const [salvandoSenha, setSalvandoSenha] = useState(false)
  const [mensagemSucesso, setMensagemSucesso] = useState('')
  const salvandoNomeRef = useRef(false)
  const salvandoEmailRef = useRef(false)
  const salvandoSenhaRef = useRef(false)

  useEffect(() => {
    setNome(usuario?.nome || '')
  }, [usuario?.nome])

  useEffect(() => {
    setEmail(usuario?.emailPendente || '')
  }, [usuario?.emailPendente])

  async function salvarNome(evento) {
    evento.preventDefault()
    if (salvandoNomeRef.current) return

    const nomeNormalizado = nome.trim()
    const novosErros = {}
    if (!nomeNormalizado) {
      novosErros.nome = 'O nome completo é obrigatório.'
    } else if (nomeNormalizado.length > TAMANHO_MAXIMO_NOME) {
      novosErros.nome = `O nome deve possuir no máximo ${TAMANHO_MAXIMO_NOME} caracteres.`
    }

    setErrosNome(novosErros)
    setErroEnvioNome('')
    if (Object.keys(novosErros).length > 0) return

    salvandoNomeRef.current = true
    setSalvandoNome(true)

    try {
      const usuarioAtualizado = await atualizarNome({ nome: nomeNormalizado })
      atualizarUsuario(usuarioAtualizado)
      setNome(usuarioAtualizado.nome)
      setMensagemSucesso('Nome atualizado com sucesso.')
    } catch (falha) {
      const erroCampo = falha.response?.data?.campos?.nome
      if (erroCampo) setErrosNome({ nome: erroCampo })
      setErroEnvioNome(obterMensagemErro(falha, 'Não foi possível atualizar o nome. Tente novamente.'))
    } finally {
      salvandoNomeRef.current = false
      setSalvandoNome(false)
    }
  }

  async function salvarEmail(evento) {
    evento.preventDefault()
    if (salvandoEmailRef.current) return

    const emailNormalizado = email.trim()
    const novosErros = {}
    if (!emailNormalizado) {
      novosErros.email = 'O e-mail é obrigatório.'
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailNormalizado)) {
      novosErros.email = 'Informe um e-mail válido.'
    }
    if (!senhaEmail) novosErros.senhaAtual = 'A senha atual é obrigatória.'

    setErrosEmail(novosErros)
    setErroEnvioEmail('')
    if (Object.keys(novosErros).length > 0) return

    salvandoEmailRef.current = true
    setSalvandoEmail(true)

    try {
      const resposta = await atualizarEmail({
        novoEmail: emailNormalizado,
        senhaAtual: senhaEmail,
      })
      atualizarUsuario(resposta.usuario)
      setEmail(resposta.usuario.emailPendente || '')
      setSenhaEmail('')
      setMensagemSucesso(resposta.mensagem)
    } catch (falha) {
      const campos = falha.response?.data?.campos
      if (campos) {
        setErrosEmail({
          email: campos.novoEmail,
          senhaAtual: campos.senhaAtual,
        })
      }
      setErroEnvioEmail(obterMensagemErro(falha, 'Não foi possível atualizar o e-mail. Tente novamente.'))
    } finally {
      salvandoEmailRef.current = false
      setSalvandoEmail(false)
    }
  }

  function alterarCampoSenha(campo, valor) {
    setSenhas((atuais) => ({ ...atuais, [campo]: valor }))
    setErrosSenha((atuais) => ({ ...atuais, [campo]: undefined }))
    setErroEnvioSenha('')
  }

  async function salvarSenha(evento) {
    evento.preventDefault()
    if (salvandoSenhaRef.current) return

    const novosErros = {}
    if (!senhas.senhaAtual) novosErros.senhaAtual = 'A senha atual é obrigatória.'
    if (!senhas.novaSenha) {
      novosErros.novaSenha = 'A nova senha é obrigatória.'
    } else if (senhas.novaSenha.length < 6) {
      novosErros.novaSenha = 'A nova senha deve possuir pelo menos 6 caracteres.'
    } else if (senhas.novaSenha === senhas.senhaAtual) {
      novosErros.novaSenha = 'A nova senha deve ser diferente da senha atual.'
    }
    if (!senhas.confirmacaoNovaSenha) {
      novosErros.confirmacaoNovaSenha = 'A confirmação da nova senha é obrigatória.'
    } else if (senhas.confirmacaoNovaSenha !== senhas.novaSenha) {
      novosErros.confirmacaoNovaSenha = 'A confirmação deve ser igual à nova senha.'
    }

    setErrosSenha(novosErros)
    setErroEnvioSenha('')
    if (Object.keys(novosErros).length > 0) return

    salvandoSenhaRef.current = true
    setSalvandoSenha(true)

    try {
      await alterarSenhaApi(senhas)
      setSenhas(SENHAS_INICIAIS)
      setMensagemSucesso('Senha alterada com sucesso.')
    } catch (falha) {
      const campos = falha.response?.data?.campos
      if (campos) setErrosSenha((atuais) => ({ ...atuais, ...campos }))
      setErroEnvioSenha(obterMensagemErro(falha, 'Não foi possível alterar a senha. Tente novamente.'))
    } finally {
      salvandoSenhaRef.current = false
      setSalvandoSenha(false)
    }
  }

  return (
    <Container maxWidth="md" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} alignItems={{ sm: 'center' }}>
            <Box sx={{ flexGrow: 1 }}>
              <Typography component="h1" variant="h4" fontWeight={800}>
                Meu perfil
              </Typography>
              <Typography color="text.secondary" sx={{ mt: 0.5 }}>
                Consulte e mantenha seus dados de acesso atualizados.
              </Typography>
            </Box>
            <Chip label={nomeTipoUsuario(usuario?.tipoUsuario)} color="primary" variant="outlined" />
          </Stack>
        </Box>

        <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 4 } }}>
          <Stack spacing={3}>
            <Box>
              <Typography component="h2" variant="h5" fontWeight={800}>
                Dados pessoais
              </Typography>
              <Typography color="text.secondary" sx={{ mt: 0.5 }}>
                Altere o nome exibido no Mantensy ou o e-mail usado para entrar.
              </Typography>
            </Box>

            <Box component="form" onSubmit={salvarNome} noValidate>
              <Stack spacing={2}>
                <Typography component="h3" variant="h6" fontWeight={700}>
                  Nome
                </Typography>
                {erroEnvioNome && <Alert severity="error">{erroEnvioNome}</Alert>}
                <TextField
                  label="Nome completo"
                  value={nome}
                  onChange={(evento) => {
                    setNome(evento.target.value)
                    setErrosNome({})
                    setErroEnvioNome('')
                  }}
                  error={Boolean(errosNome.nome)}
                  helperText={errosNome.nome || `Máximo de ${TAMANHO_MAXIMO_NOME} caracteres.`}
                  autoComplete="name"
                  required
                  fullWidth
                  disabled={salvandoNome}
                  slotProps={{ htmlInput: { maxLength: TAMANHO_MAXIMO_NOME } }}
                />
                <Button
                  type="submit"
                  variant="contained"
                  disabled={salvandoNome}
                  sx={{ alignSelf: { xs: 'stretch', sm: 'flex-start' } }}
                >
                  {salvandoNome ? (
                    <CircularProgress size={22} color="inherit" aria-label="Salvando nome" />
                  ) : (
                    'Salvar nome'
                  )}
                </Button>
              </Stack>
            </Box>

            <Divider />

            <Box component="form" onSubmit={salvarEmail} noValidate>
              <Stack spacing={2}>
                <Box>
                  <Typography component="h3" variant="h6" fontWeight={700}>
                    E-mail
                  </Typography>
                  <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                    Confirme sua senha atual para alterar o e-mail.
                  </Typography>
                </Box>
                {erroEnvioEmail && <Alert severity="error">{erroEnvioEmail}</Alert>}
                {usuario?.emailPendente && (
                  <Alert severity="info">
                    Novo e-mail aguardando confirmação: {usuario.emailPendente}
                  </Alert>
                )}
                <Box
                  sx={{
                    display: 'grid',
                    gridTemplateColumns: { xs: 'minmax(0, 1fr)', sm: 'repeat(2, minmax(0, 1fr))' },
                    gap: 2,
                  }}
                >
                  <TextField
                    label="E-mail atual"
                    type="email"
                    value={usuario?.email || ''}
                    fullWidth
                    disabled
                  />
                  <TextField
                    label="Novo e-mail"
                    type="email"
                    value={email}
                    onChange={(evento) => {
                      setEmail(evento.target.value)
                      setErrosEmail((atuais) => ({ ...atuais, email: undefined }))
                      setErroEnvioEmail('')
                    }}
                    error={Boolean(errosEmail.email)}
                    helperText={errosEmail.email}
                    autoComplete="new-email"
                    required
                    fullWidth
                    disabled={salvandoEmail}
                  />
                  <CampoSenha
                    label="Senha atual"
                    value={senhaEmail}
                    onChange={(evento) => {
                      setSenhaEmail(evento.target.value)
                      setErrosEmail((atuais) => ({ ...atuais, senhaAtual: undefined }))
                      setErroEnvioEmail('')
                    }}
                    error={errosEmail.senhaAtual}
                    helperText="Necessária para confirmar a alteração."
                    autoComplete="current-password"
                    disabled={salvandoEmail}
                  />
                </Box>
                <Button
                  type="submit"
                  variant="contained"
                  disabled={salvandoEmail}
                  sx={{ alignSelf: { xs: 'stretch', sm: 'flex-start' } }}
                >
                  {salvandoEmail ? (
                    <CircularProgress size={22} color="inherit" aria-label="Salvando e-mail" />
                  ) : (
                    'Enviar confirmação'
                  )}
                </Button>
              </Stack>
            </Box>
          </Stack>
        </Paper>

        <Paper component="section" variant="outlined" sx={{ p: { xs: 2.5, sm: 4 } }}>
          <Box component="form" onSubmit={salvarSenha} noValidate>
            <Stack spacing={3}>
              <Box>
                <Typography component="h2" variant="h5" fontWeight={800}>
                  Segurança
                </Typography>
                <Typography color="text.secondary" sx={{ mt: 0.5 }}>
                  Altere sua senha sem encerrar a sessão atual.
                </Typography>
              </Box>
              {erroEnvioSenha && <Alert severity="error">{erroEnvioSenha}</Alert>}
              <Box
                sx={{
                  display: 'grid',
                  gridTemplateColumns: { xs: 'minmax(0, 1fr)', sm: 'repeat(2, minmax(0, 1fr))' },
                  gap: 2,
                }}
              >
                <Box sx={{ gridColumn: { sm: '1 / -1' } }}>
                  <CampoSenha
                    label="Senha atual"
                    value={senhas.senhaAtual}
                    onChange={(evento) => alterarCampoSenha('senhaAtual', evento.target.value)}
                    error={errosSenha.senhaAtual}
                    autoComplete="current-password"
                    disabled={salvandoSenha}
                  />
                </Box>
                <CampoSenha
                  label="Nova senha"
                  value={senhas.novaSenha}
                  onChange={(evento) => alterarCampoSenha('novaSenha', evento.target.value)}
                  error={errosSenha.novaSenha}
                  helperText="Mínimo de 6 caracteres."
                  autoComplete="new-password"
                  disabled={salvandoSenha}
                />
                <CampoSenha
                  label="Confirmar nova senha"
                  value={senhas.confirmacaoNovaSenha}
                  onChange={(evento) => alterarCampoSenha('confirmacaoNovaSenha', evento.target.value)}
                  error={errosSenha.confirmacaoNovaSenha}
                  autoComplete="new-password"
                  disabled={salvandoSenha}
                />
              </Box>
              <Button
                type="submit"
                variant="contained"
                disabled={salvandoSenha}
                sx={{ alignSelf: { xs: 'stretch', sm: 'flex-start' } }}
              >
                {salvandoSenha ? (
                  <CircularProgress size={22} color="inherit" aria-label="Alterando senha" />
                ) : (
                  'Alterar senha'
                )}
              </Button>
            </Stack>
          </Box>
        </Paper>

        {usuario?.tipoUsuario === 'PROPRIETARIO' && (
          <TelegramSection aoAtualizar={setMensagemSucesso} />
        )}

        {usuario?.tipoUsuario === 'EMPRESA' && (
          <DadosEmpresaSection aoAtualizar={setMensagemSucesso} />
        )}
      </Stack>

      <Snackbar
        open={Boolean(mensagemSucesso)}
        autoHideDuration={4500}
        onClose={() => setMensagemSucesso('')}
        message={mensagemSucesso}
        anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
      />
    </Container>
  )
}
