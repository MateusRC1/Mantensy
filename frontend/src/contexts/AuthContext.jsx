import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api, { EVENTO_SESSAO_EXPIRADA } from '../api/api'
import { obterToken, removerToken, salvarToken } from '../api/token'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [usuario, setUsuario] = useState(null)
  const [loading, setLoading] = useState(true)
  const navigate = useNavigate()

  useEffect(() => {
    function encerrarSessaoExpirada() {
      setUsuario(null)
      setLoading(false)
      navigate('/login', { replace: true })
    }

    window.addEventListener(EVENTO_SESSAO_EXPIRADA, encerrarSessaoExpirada)

    return () => {
      window.removeEventListener(EVENTO_SESSAO_EXPIRADA, encerrarSessaoExpirada)
    }
  }, [navigate])

  useEffect(() => {
    let ativo = true

    async function carregarUsuarioAtual() {
      const token = obterToken()

      if (!token) {
        setLoading(false)
        return
      }

      try {
        const resposta = await api.get('/api/auth/me')

        if (ativo) {
          setUsuario(resposta.data)
        }
      } catch (erro) {
        if (erro.response?.status === 401 || erro.response?.status === 403) {
          removerToken()
        }

        if (ativo) {
          setUsuario(null)
        }
      } finally {
        if (ativo) {
          setLoading(false)
        }
      }
    }

    carregarUsuarioAtual()

    return () => {
      ativo = false
    }
  }, [])

  const login = useCallback(async (email, senha) => {
    const resposta = await api.post('/api/auth/login', { email, senha })
    const { token, usuario: usuarioAutenticado } = resposta.data

    salvarToken(token)
    setUsuario(usuarioAutenticado)

    return usuarioAutenticado
  }, [])

  const logout = useCallback(() => {
    removerToken()
    setUsuario(null)
    navigate('/login', { replace: true })
  }, [navigate])

  const valor = useMemo(
    () => ({
      usuario,
      autenticado: Boolean(usuario),
      loading,
      login,
      logout,
    }),
    [usuario, loading, login, logout],
  )

  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const contexto = useContext(AuthContext)

  if (!contexto) {
    throw new Error('useAuth deve ser utilizado dentro de AuthProvider.')
  }

  return contexto
}
