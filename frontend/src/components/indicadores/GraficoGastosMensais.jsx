import { Box, Typography, useTheme } from '@mui/material'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { formatarMesAno, formatarMoeda } from '../../utils/formatadores'

export default function GraficoGastosMensais({ dados }) {
  const theme = useTheme()
  const dadosFormatados = dados.map((item) => ({
    manutencao: Number(item.manutencao) || 0,
    trocaOleo: Number(item.trocaOleo) || 0,
    abastecimento: Number(item.abastecimento) || 0,
    periodo: formatarMesAno(item.ano, item.mes),
  }))
  const possuiDados = dadosFormatados.some(
    (item) => Number(item.manutencao) > 0 || Number(item.trocaOleo) > 0 || Number(item.abastecimento) > 0,
  )

  if (!possuiDados) {
    return <Typography color="text.secondary">Não há gastos registrados para este período.</Typography>
  }

  return (
    <Box
      role="img"
      aria-label="Gráfico de gastos mensais por tipo de registro"
      sx={{ width: '100%', height: { xs: 290, sm: 320 } }}
    >
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={dadosFormatados} margin={{ top: 8, right: 8, left: 0, bottom: 8 }}>
          <CartesianGrid strokeDasharray="3 3" stroke={theme.palette.divider} />
          <XAxis dataKey="periodo" tick={{ fontSize: 12 }} minTickGap={12} />
          <YAxis tickFormatter={(valor) => formatarMoeda(valor)} width={88} tick={{ fontSize: 11 }} />
          <Tooltip formatter={(valor, nome) => [formatarMoeda(valor), nome]} />
          <Legend />
          <Bar
            dataKey="manutencao"
            name="Manutenção"
            fill={theme.palette.primary.main}
            radius={[3, 3, 0, 0]}
            isAnimationActive={false}
          />
          <Bar
            dataKey="trocaOleo"
            name="Troca de óleo"
            fill={theme.palette.secondary.main}
            radius={[3, 3, 0, 0]}
            isAnimationActive={false}
          />
          <Bar
            dataKey="abastecimento"
            name="Abastecimento"
            fill={theme.palette.warning.main}
            radius={[3, 3, 0, 0]}
            isAnimationActive={false}
          />
        </BarChart>
      </ResponsiveContainer>
    </Box>
  )
}
