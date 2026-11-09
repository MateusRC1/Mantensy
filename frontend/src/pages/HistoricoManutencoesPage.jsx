import { useCallback, useEffect, useState } from 'react'
import { Box, Button, Container, Stack, Typography } from '@mui/material'
import { Link, useParams } from 'react-router-dom'
import { listarRegistrosPorVeiculo } from '../api/registros'
import HistoricoManutencoes from '../components/registros/HistoricoManutencoes'

function mensagemErro(falha) {
  const status = falha.response?.status
  if (status === 403) return 'Você não possui permissão para visualizar o histórico deste veículo.'
  if (status === 404) return 'Veículo não encontrado.'
  return status === 401 ? '' : 'Não foi possível carregar o histórico de manutenções.'
}

export default function HistoricoManutencoesPage() {
  const { id } = useParams()
  const [registros, setRegistros] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  const carregarRegistros = useCallback(async () => {
    setCarregando(true)
    setErro('')

    try {
      const resposta = await listarRegistrosPorVeiculo(id)
      setRegistros(Array.isArray(resposta) ? resposta : [])
    } catch (falha) {
      setRegistros([])
      setErro(mensagemErro(falha))
    } finally {
      setCarregando(false)
    }
  }, [id])

  useEffect(() => {
    carregarRegistros()
  }, [carregarRegistros])

  return (
    <Container maxWidth="lg" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Button component={Link} to={`/proprietario/veiculos/${id}`} color="inherit" sx={{ mb: 1 }}>
            Voltar para o veículo
          </Button>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Histórico completo de manutenções
          </Typography>
        </Box>

        <HistoricoManutencoes
          registros={registros}
          carregando={carregando}
          erro={erro}
          aoTentarNovamente={carregarRegistros}
        />
      </Stack>
    </Container>
  )
}
