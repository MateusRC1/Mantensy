import { Box, Typography, useTheme } from '@mui/material'
import {
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { formatarData, formatarDataHora, formatarQuilometragem } from '../../utils/formatadores'

function TooltipQuilometragem({ active, payload }) {
  if (!active || !payload?.length) return null

  const serieQuilometragem = payload.find((entrada) => entrada.dataKey === 'quilometragem')
  const registroAtivo = serieQuilometragem?.payload
  const valorQuilometragem = registroAtivo?.quilometragem

  if (
    valorQuilometragem == null ||
    !Number.isFinite(Number(valorQuilometragem)) ||
    !registroAtivo?.dataRegistro
  ) {
    return null
  }

  return (
    <Box
      sx={{
        bgcolor: 'background.paper',
        border: 1,
        borderColor: 'divider',
        borderRadius: 1,
        p: 1.25,
      }}
    >
      <Typography variant="body2" sx={{ mb: 0.5 }}>
        {formatarDataHora(registroAtivo.dataRegistro)}
      </Typography>
      <Typography variant="body2" color="primary.main">
        Quilometragem: {formatarQuilometragem(valorQuilometragem)}
      </Typography>
    </Box>
  )
}

export default function GraficoQuilometragem({ registros }) {
  const theme = useTheme()
  const dados = [...registros]
    .sort((primeiro, segundo) => new Date(primeiro.dataRegistro) - new Date(segundo.dataRegistro))
    .map((registro) => ({
      dataRegistro: registro.dataRegistro,
      quilometragem: Number(registro.quilometragem),
    }))
    .filter((registro) => Number.isFinite(registro.quilometragem))

  if (dados.length === 0) {
    return <Typography color="text.secondary">Este veículo ainda não possui histórico de quilometragem.</Typography>
  }

  return (
    <Box
      role="img"
      aria-label="Gráfico de evolução da quilometragem do veículo selecionado"
      sx={{ width: '100%', height: { xs: 290, sm: 320 } }}
    >
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={dados} margin={{ top: 8, right: 16, left: 0, bottom: 8 }}>
          <CartesianGrid strokeDasharray="3 3" stroke={theme.palette.divider} />
          <XAxis
            dataKey="dataRegistro"
            tickFormatter={formatarData}
            tick={{ fontSize: 12 }}
            minTickGap={18}
          />
          <YAxis tickFormatter={(valor) => formatarQuilometragem(valor)} width={92} tick={{ fontSize: 11 }} />
          <Tooltip content={<TooltipQuilometragem />} />
          <Legend />
          <Line
            type="monotone"
            dataKey="quilometragem"
            name="Quilometragem"
            stroke={theme.palette.primary.main}
            strokeWidth={3}
            dot={{ r: 3 }}
            activeDot={{ r: 5 }}
            isAnimationActive={false}
          />
        </LineChart>
      </ResponsiveContainer>
    </Box>
  )
}
