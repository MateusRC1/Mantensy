import { useCallback, useEffect, useState } from 'react'
import { Box, Button, Container, Stack, Typography } from '@mui/material'
import { Link, useParams } from 'react-router-dom'
import { listarHistoricoQuilometragem } from '../api/veiculos'
import HistoricoQuilometragem from '../components/veiculos/HistoricoQuilometragem'

function mensagemErro(falha) {
  const status = falha.response?.status
  if (!falha.response) return 'Não foi possível conectar ao servidor para carregar o histórico.'
  if (status === 403) return 'Você não possui permissão para acessar o histórico deste veículo.'
  if (status === 404) return 'Veículo não encontrado.'
  return status === 401 ? '' : 'Não foi possível carregar o histórico de quilometragem.'
}

export default function HistoricoQuilometragemPage() {
  const { id } = useParams()
  const [registros, setRegistros] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  const carregarHistorico = useCallback(async () => {
    setCarregando(true)
    setErro('')

    try {
      const resposta = await listarHistoricoQuilometragem(id)
      setRegistros(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setRegistros([])
      setErro(mensagemErro(falha))
    } finally {
      setCarregando(false)
    }
  }, [id])

  useEffect(() => {
    carregarHistorico()
  }, [carregarHistorico])

  return (
    <Container maxWidth="md" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Button component={Link} to={`/proprietario/veiculos/${id}`} color="inherit" sx={{ mb: 1 }}>
            Voltar para o veículo
          </Button>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Histórico completo de quilometragem
          </Typography>
        </Box>

        <HistoricoQuilometragem
          registros={registros}
          carregando={carregando}
          erro={erro}
          aoTentarNovamente={carregarHistorico}
        />
      </Stack>
    </Container>
  )
}
