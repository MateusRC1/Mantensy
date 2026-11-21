import { Box, Button, Card, CardActions, CardContent, Chip, Stack, Typography } from '@mui/material'
import { Link } from 'react-router-dom'
import { apresentarTipoCombustivel, formatarQuilometragem } from '../../utils/formatadores'
import FotoVeiculo from './FotoVeiculo'

export default function VeiculoCard({ veiculo }) {
  return (
    <Card
      variant="outlined"
      sx={{ height: '100%', display: 'flex', flexDirection: 'column', overflow: 'hidden' }}
    >
      <FotoVeiculo
        veiculoId={veiculo.id}
        possuiFoto={Boolean(veiculo.possuiFoto)}
        chaveAtualizacao={veiculo.fotoVersao || 0}
        alt={`Foto de ${veiculo.marca} ${veiculo.modelo}`}
        altura={155}
        sx={{ borderBottom: 1, borderColor: 'divider' }}
      />
      <CardContent sx={{ flexGrow: 1, p: 3 }}>
        <Stack spacing={2}>
          <Box>
            <Typography component="h2" variant="h6" fontWeight={800}>
              {veiculo.marca} {veiculo.modelo}
            </Typography>
            <Chip label={veiculo.placa} size="small" variant="outlined" sx={{ mt: 1, fontWeight: 700 }} />
          </Box>

          <Box>
            {veiculo.ano != null && (
              <Typography variant="body2" color="text.secondary">
                Ano: {veiculo.ano}
              </Typography>
            )}
            <Typography variant="body2" color="text.secondary">
              Combustível: {apresentarTipoCombustivel(veiculo.tipoCombustivel)}
            </Typography>
            <Typography variant="h6" color="secondary.main" fontWeight={800}>
              {formatarQuilometragem(veiculo.quilometragemAtual)}
            </Typography>
          </Box>
        </Stack>
      </CardContent>

      <CardActions sx={{ px: 3, pb: 3, pt: 0 }}>
        <Button component={Link} to={`/proprietario/veiculos/${veiculo.id}`} variant="outlined" fullWidth>
          Ver veículo
        </Button>
      </CardActions>
    </Card>
  )
}
