import {
  Box,
  Button,
  Checkbox,
  FormControl,
  FormHelperText,
  InputLabel,
  ListItemText,
  MenuItem,
  Paper,
  Select,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { apresentarTipoAlerta } from '../../utils/formatadores'

export function tipoPermiteIntervalos(tipo) {
  return tipo !== 'ABASTECIMENTO'
}

export default function RegistroItemForm({
  indice,
  item,
  erros = {},
  alertas = [],
  alertasSelecionadosEmOutrosItens = [],
  exibirIntervalos = true,
  podeRemover,
  desabilitado,
  aoAlterar,
  aoRemover,
}) {
  function alterarCampo(campo, valor) {
    aoAlterar(item.chave, campo, valor)
  }

  return (
    <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
      <Stack spacing={2.5}>
        <Stack direction="row" justifyContent="space-between" alignItems="center" spacing={2}>
          <Typography component="h3" variant="subtitle1" fontWeight={800}>
            Item {indice + 1}
          </Typography>
          {podeRemover && (
            <Button color="error" size="small" disabled={desabilitado} onClick={() => aoRemover(item.chave)}>
              Remover item
            </Button>
          )}
        </Stack>

        <TextField
          label="Nome do item"
          value={item.nomeItem}
          onChange={(evento) => alterarCampo('nomeItem', evento.target.value)}
          error={Boolean(erros.nomeItem)}
          helperText={erros.nomeItem}
          disabled={desabilitado}
          required
          fullWidth
        />

        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))' },
            gap: 2,
          }}
        >
          <TextField
            label="Quantidade"
            value={item.quantidade}
            onChange={(evento) => alterarCampo('quantidade', evento.target.value)}
            error={Boolean(erros.quantidade)}
            helperText={erros.quantidade || 'Aceita valores decimais, como 4,5.'}
            disabled={desabilitado}
            required
            fullWidth
            slotProps={{ htmlInput: { inputMode: 'decimal' } }}
          />
          <TextField
            label="Valor unitário"
            value={item.valorUnitario}
            onChange={(evento) => alterarCampo('valorUnitario', evento.target.value)}
            error={Boolean(erros.valorUnitario)}
            helperText={erros.valorUnitario || 'Informe o valor em reais.'}
            disabled={desabilitado}
            required
            fullWidth
            slotProps={{ htmlInput: { inputMode: 'decimal' } }}
          />
          {exibirIntervalos && (
            <>
              <TextField
                label="Intervalo em km"
                type="number"
                value={item.intervaloKm}
                onChange={(evento) => alterarCampo('intervaloKm', evento.target.value)}
                error={Boolean(erros.intervaloKm)}
                helperText={erros.intervaloKm}
                disabled={desabilitado}
                fullWidth
                slotProps={{ htmlInput: { min: 1, step: 1 } }}
              />
              <TextField
                label="Intervalo em meses"
                type="number"
                value={item.intervaloMeses}
                onChange={(evento) => alterarCampo('intervaloMeses', evento.target.value)}
                error={Boolean(erros.intervaloMeses)}
                helperText={erros.intervaloMeses}
                disabled={desabilitado}
                fullWidth
                slotProps={{ htmlInput: { min: 1, step: 1 } }}
              />
            </>
          )}
        </Box>

        {exibirIntervalos && (
          <Typography variant="body2" color="text.secondary">
            Preencha os intervalos quando este item possuir uma próxima manutenção recomendada.
            Os limites serão calculados pelo Mantensy.
          </Typography>
        )}

        {alertas.length > 0 && (
          <FormControl fullWidth error={Boolean(erros.alertasResolvidosIds)} disabled={desabilitado}>
            <InputLabel id={`alertas-item-${item.chave}`}>Alertas resolvidos por este item</InputLabel>
            <Select
              labelId={`alertas-item-${item.chave}`}
              multiple
              value={item.alertasResolvidosIds}
              label="Alertas resolvidos por este item"
              onChange={(evento) => {
                const valor = evento.target.value
                alterarCampo(
                  'alertasResolvidosIds',
                  typeof valor === 'string' ? valor.split(',').map(Number) : valor,
                )
              }}
              renderValue={(selecionados) =>
                alertas
                  .filter((alerta) => selecionados.includes(alerta.id))
                  .map((alerta) => alerta.nomeItem)
                  .join(', ')
              }
            >
              {alertas.map((alerta) => {
                const selecionadoEmOutroItem = alertasSelecionadosEmOutrosItens.includes(alerta.id)
                return (
                  <MenuItem key={alerta.id} value={alerta.id} disabled={selecionadoEmOutroItem}>
                    <Checkbox checked={item.alertasResolvidosIds.includes(alerta.id)} />
                    <ListItemText
                      primary={alerta.nomeItem}
                      secondary={apresentarTipoAlerta(alerta.tipo)}
                    />
                  </MenuItem>
                )
              })}
            </Select>
            <FormHelperText>
              {erros.alertasResolvidosIds ||
                'Selecione somente os alertas que este serviço realmente resolve. A associação só será efetivada ao salvar.'}
            </FormHelperText>
          </FormControl>
        )}
      </Stack>
    </Paper>
  )
}
