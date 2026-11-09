import { Box, Typography, useTheme } from '@mui/material'
import { Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts'
import { apresentarStatusRegistro, formatarQuantidade } from '../../utils/formatadores'

const STATUS = ['PENDENTE_APROVACAO', 'APROVADO', 'RECUSADO']

export default function GraficoRegistrosPorStatus({ resumo }) {
  const theme = useTheme()
  const quantidades = {
    PENDENTE_APROVACAO: resumo.pendentes,
    APROVADO: resumo.aprovados,
    RECUSADO: resumo.recusados,
  }
  const cores = {
    PENDENTE_APROVACAO: theme.palette.warning.main,
    APROVADO: theme.palette.success.main,
    RECUSADO: theme.palette.error.main,
  }
  const dados = STATUS.map((status) => ({
    status,
    nome: apresentarStatusRegistro(status),
    quantidade: quantidades[status],
  }))

  if (!dados.some((item) => item.quantidade > 0)) {
    return <Typography color="text.secondary">Ainda não há registros enviados para apresentar.</Typography>
  }

  return (
    <Box
      role="img"
      aria-label="Gráfico de registros enviados por status"
      sx={{ width: '100%', height: { xs: 280, sm: 320 } }}
    >
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={dados}
            dataKey="quantidade"
            nameKey="nome"
            innerRadius="42%"
            outerRadius="72%"
            paddingAngle={2}
            isAnimationActive={false}
          >
            {dados.map((item) => (
              <Cell key={item.status} fill={cores[item.status]} />
            ))}
          </Pie>
          <Tooltip formatter={(valor) => [formatarQuantidade(valor), 'Registros']} />
          <Legend />
        </PieChart>
      </ResponsiveContainer>
    </Box>
  )
}
