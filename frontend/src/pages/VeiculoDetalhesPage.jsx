import { useEffect, useState } from 'react'
import { Alert, Box, Button, Container, Divider, Paper, Skeleton, Stack, Typography } from '@mui/material'
import { Link, useParams } from 'react-router-dom'
import { buscarVeiculoPorId } from '../api/veiculos'
import { formatarQuilometragem } from '../utils/formatadores'

function DetalhesCarregando() {
  return (
    <Paper variant="outlined" sx={{ p: { xs: 3, sm: 4 } }} aria-label="Carregando veículo">
      <Skeleton variant="text" width="55%" height={48} />
      <Skeleton variant="text" width={110} height={28} />
      <Divider sx={{ my: 3 }} />
      <Stack spacing={1.5}>
        <Skeleton variant="text" width="35%" />
        <Skeleton variant="text" width="40%" />
        <Skeleton variant="text" width="30%" />
      </Stack>
    </Paper>
  )
}

export default function VeiculoDetalhesPage() {
  const { id } = useParams()
  const [veiculo, setVeiculo] = useState(null)
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  useEffect(() => {
    let ativo = true

    async function carregarVeiculo() {
      setCarregando(true)
      setErro('')

      try {
        const resposta = await buscarVeiculoPorId(id)
        if (ativo) setVeiculo(resposta)
      } catch (falha) {
        if (!ativo) return

        const status = falha.response?.status
        if (!falha.response) {
          setErro('Não foi possível conectar ao servidor para carregar o veículo.')
        } else if (status === 403) {
          setErro('Você não possui permissão para acessar este veículo.')
        } else if (status === 404 || status === 400) {
          setErro('Veículo não encontrado.')
        } else if (status !== 401) {
          setErro('Não foi possível carregar o veículo. Tente novamente.')
        }
      } finally {
        if (ativo) setCarregando(false)
      }
    }

    carregarVeiculo()

    return () => {
      ativo = false
    }
  }, [id])

  return (
    <Container maxWidth="md" sx={{ py: { xs: 3, sm: 5 } }}>
      <Stack spacing={3}>
        <Box>
          <Button component={Link} to="/proprietario/veiculos" color="inherit" sx={{ mb: 1 }}>
            Voltar para meus veículos
          </Button>
          <Typography component="h1" variant="h4" fontWeight={800}>
            Detalhes do veículo
          </Typography>
        </Box>

        {carregando && <DetalhesCarregando />}

        {!carregando && erro && <Alert severity="error">{erro}</Alert>}

        {!carregando && !erro && veiculo && (
          <Paper variant="outlined" sx={{ p: { xs: 3, sm: 4 } }}>
            <Typography component="h2" variant="h4" fontWeight={800}>
              {veiculo.marca} {veiculo.modelo}
            </Typography>
            <Typography color="primary.main" fontWeight={800} sx={{ mt: 0.5 }}>
              {veiculo.placa}
            </Typography>

            <Divider sx={{ my: 3 }} />

            <Stack spacing={2}>
              <Box>
                <Typography variant="caption" color="text.secondary">
                  Marca
                </Typography>
                <Typography fontWeight={700}>{veiculo.marca}</Typography>
              </Box>
              <Box>
                <Typography variant="caption" color="text.secondary">
                  Modelo
                </Typography>
                <Typography fontWeight={700}>{veiculo.modelo}</Typography>
              </Box>
              <Box>
                <Typography variant="caption" color="text.secondary">
                  Placa
                </Typography>
                <Typography fontWeight={700}>{veiculo.placa}</Typography>
              </Box>
              {veiculo.ano != null && (
                <Box>
                  <Typography variant="caption" color="text.secondary">
                    Ano
                  </Typography>
                  <Typography fontWeight={700}>{veiculo.ano}</Typography>
                </Box>
              )}
              <Box>
                <Typography variant="caption" color="text.secondary">
                  Quilometragem atual
                </Typography>
                <Typography variant="h6" fontWeight={800}>
                  {formatarQuilometragem(veiculo.quilometragemAtual)}
                </Typography>
              </Box>
            </Stack>
          </Paper>
        )}
      </Stack>
    </Container>
  )
}
