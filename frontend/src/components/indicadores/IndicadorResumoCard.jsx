import { Card, CardContent, Skeleton, Stack, Typography } from '@mui/material'

export default function IndicadorResumoCard({ titulo, valor, carregando }) {
  return (
    <Card variant="outlined" sx={{ height: '100%' }}>
      <CardContent sx={{ p: 3 }}>
        <Stack spacing={1}>
          <Typography color="text.secondary" fontWeight={700}>
            {titulo}
          </Typography>
          {carregando ? (
            <Skeleton variant="text" width="70%" height={48} />
          ) : (
            <Typography variant="h5" color="secondary.main" fontWeight={800}>
              {valor}
            </Typography>
          )}
        </Stack>
      </CardContent>
    </Card>
  )
}
