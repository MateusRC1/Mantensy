import { Box, Typography, useTheme } from '@mui/material'
import { Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts'
import { apresentarTipoRegistro, formatarQuantidade } from '../../utils/formatadores'

export default function GraficoRegistrosPorTipo({ dados }) {
  const theme = useTheme()
  const cores = {
    MANUTENCAO: theme.palette.primary.main,
    TROCA_OLEO: theme.palette.secondary.main,
    ABASTECIMENTO: theme.palette.warning.main,
  }
  const dadosFormatados = dados.map((item) => ({
    ...item,
    nome: apresentarTipoRegistro(item.tipo),
    quantidade: Number(item.quantidade) || 0,
  }))
  const possuiDados = dadosFormatados.some((item) => item.quantidade > 0)

  if (!possuiDados) {
    return <Typography color="text.secondary">Não há registros suficientes para este período.</Typography>
  }

  return (
    <Box
      role="img"
      aria-label="Gráfico de distribuição dos registros por tipo"
      sx={{ width: '100%', height: { xs: 290, sm: 320 } }}
    >
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={dadosFormatados}
            dataKey="quantidade"
            nameKey="nome"
            innerRadius="42%"
            outerRadius="72%"
            paddingAngle={2}
            isAnimationActive={false}
          >
            {dadosFormatados.map((item) => (
              <Cell key={item.tipo} fill={cores[item.tipo]} />
            ))}
          </Pie>
          <Tooltip formatter={(valor) => [formatarQuantidade(valor), 'Registros']} />
          <Legend />
        </PieChart>
      </ResponsiveContainer>
    </Box>
  )
}
