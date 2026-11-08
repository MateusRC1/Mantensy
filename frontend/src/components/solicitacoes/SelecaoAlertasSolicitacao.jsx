import {
  Alert,
  Box,
  Button,
  FormControl,
  InputLabel,
  ListItemText,
  MenuItem,
  Paper,
  Select,
  Skeleton,
  Stack,
  Typography,
} from '@mui/material'
import {
  apresentarMotivoAlerta,
  apresentarTipoAlerta,
  formatarData,
  formatarQuilometragem,
} from '../../utils/formatadores'
import { listarAlertasDisponiveisParaItem } from '../../utils/resolucoesAlertas'

function descreverAlerta(alerta) {
  const detalhes = [apresentarTipoAlerta(alerta.tipo), apresentarMotivoAlerta(alerta.motivo)]
  if (alerta.quilometragemLimite != null) {
    detalhes.push(formatarQuilometragem(alerta.quilometragemLimite))
  }
  if (alerta.dataLimite != null) {
    detalhes.push(`Até ${formatarData(alerta.dataLimite)}`)
  }
  return detalhes.join(' · ')
}

function ItemComSelecaoAlerta({ item, alertas, selecoes, aoAlterar, desabilitado }) {
  const alertaSelecionadoId = selecoes[item.id] ?? ''
  const alertasDisponiveis = listarAlertasDisponiveisParaItem(alertas, selecoes, item.id)

  return (
    <Paper variant="outlined" sx={{ p: 2.25 }}>
      <Stack spacing={1.5}>
        <Typography fontWeight={800}>{item.nomeItem}</Typography>
        <FormControl fullWidth size="small" disabled={desabilitado}>
          <InputLabel id={`alerta-item-${item.id}`}>Alerta resolvido</InputLabel>
          <Select
            labelId={`alerta-item-${item.id}`}
            value={alertaSelecionadoId}
            label="Alerta resolvido"
            onChange={(event) => aoAlterar(item.id, event.target.value)}
          >
            <MenuItem value="">
              <em>Nenhum alerta</em>
            </MenuItem>
            {alertasDisponiveis.map((alerta) => (
              <MenuItem key={alerta.id} value={alerta.id}>
                <ListItemText primary={alerta.nomeItem} secondary={descreverAlerta(alerta)} />
              </MenuItem>
            ))}
          </Select>
        </FormControl>
      </Stack>
    </Paper>
  )
}

export default function SelecaoAlertasSolicitacao({
  alertas,
  itens,
  selecoes,
  carregando,
  erro,
  aoAlterar,
  aoRecarregar,
  desabilitado,
}) {
  return (
    <Box component="section">
      <Stack direction="row" justifyContent="space-between" alignItems="center" spacing={2} sx={{ mb: 1 }}>
        <Typography component="h3" variant="h6" fontWeight={800}>
          Alertas a resolver
        </Typography>
        {!carregando && (
          <Button size="small" onClick={aoRecarregar} disabled={desabilitado}>
            Atualizar alertas
          </Button>
        )}
      </Stack>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        A resolução é opcional. Cada item pode resolver no máximo um alerta, e cada alerta só pode ser usado uma vez.
      </Typography>

      {carregando && (
        <Stack spacing={1.5} aria-label="Carregando alertas ativos">
          <Skeleton variant="rounded" height={120} />
          <Skeleton variant="rounded" height={120} />
        </Stack>
      )}

      {!carregando && erro && (
        <Alert
          severity="error"
          action={
            <Button color="inherit" size="small" onClick={aoRecarregar} disabled={desabilitado}>
              Tentar novamente
            </Button>
          }
        >
          {erro}
        </Alert>
      )}

      {!carregando && !erro && alertas.length === 0 && (
        <Alert severity="info" variant="outlined">
          Este veículo não possui alertas ativos para resolver.
        </Alert>
      )}

      {!carregando && !erro && alertas.length > 0 && (
        <Stack spacing={1.5}>
          {itens.map((item) => (
            <ItemComSelecaoAlerta
              key={item.id}
              item={item}
              alertas={alertas}
              selecoes={selecoes}
              aoAlterar={aoAlterar}
              desabilitado={desabilitado}
            />
          ))}
        </Stack>
      )}
    </Box>
  )
}
