import { Box, Typography, useTheme } from '@mui/material'
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { formatarMesAno, formatarQuantidade } from '../../utils/formatadores'

export default function GraficoRegistrosMensais({ dados }) {
  const theme = useTheme()
  const dadosFormatados = dados.map((item) => ({
    ...item,
    periodo: formatarMesAno(item.ano, item.mes),
  }))

  if (!dadosFormatados.some((item) => item.quantidade > 0)) {
    return <Typography color="text.secondary">Não há registros enviados nos últimos 12 meses.</Typography>
  }

  return (
    <Box
      role="img"
      aria-label="Gráfico de registros enviados nos últimos 12 meses"
      sx={{ width: '100%', height: { xs: 280, sm: 320 } }}
    >
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={dadosFormatados} margin={{ top: 8, right: 8, left: 0, bottom: 8 }}>
          <CartesianGrid strokeDasharray="3 3" stroke={theme.palette.divider} />
          <XAxis dataKey="periodo" tick={{ fontSize: 11 }} minTickGap={10} />
          <YAxis allowDecimals={false} tick={{ fontSize: 11 }} width={40} />
          <Tooltip formatter={(valor) => [formatarQuantidade(valor), 'Registros enviados']} />
          <Legend />
          <Bar
            dataKey="quantidade"
            name="Registros enviados"
            fill={theme.palette.primary.main}
            radius={[4, 4, 0, 0]}
            isAnimationActive={false}
          />
        </BarChart>
      </ResponsiveContainer>
    </Box>
  )
}
