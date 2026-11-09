import { Button, Card, CardActions, CardContent, Skeleton, Stack, Typography } from '@mui/material'
import { Link } from 'react-router-dom'

export default function DashboardResumoCard({ titulo, valor, carregando, erro, textoAcao, destino }) {
  return (
    <Card variant="outlined" sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
      <CardContent sx={{ flexGrow: 1, p: 3 }}>
        <Stack spacing={1}>
          <Typography color="text.secondary" fontWeight={700}>
            {titulo}
          </Typography>
          {carregando ? (
            <Skeleton variant="text" width={72} height={58} />
          ) : (
            <Typography variant="h3" color="secondary.main" fontWeight={800}>
              {erro ? '—' : valor}
            </Typography>
          )}
          {erro && !carregando && (
            <Typography variant="caption" color="error.main">
              Informação indisponível
            </Typography>
          )}
        </Stack>
      </CardContent>
      <CardActions sx={{ px: 3, pb: 2.5, pt: 0 }}>
        <Button component={Link} to={destino} size="small">
          {textoAcao}
        </Button>
      </CardActions>
    </Card>
  )
}
