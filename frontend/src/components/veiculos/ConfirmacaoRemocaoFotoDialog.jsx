import { Alert, Button, CircularProgress, Dialog, DialogActions, DialogContent, DialogTitle, Typography } from '@mui/material'

export default function ConfirmacaoRemocaoFotoDialog({
  aberto,
  processando,
  erro,
  aoConfirmar,
  aoFechar,
}) {
  return (
    <Dialog open={aberto} onClose={processando ? undefined : aoFechar} fullWidth maxWidth="sm">
      <DialogTitle fontWeight={800}>Remover foto</DialogTitle>
      <DialogContent dividers>
        {erro && <Alert severity="error" sx={{ mb: 2 }}>{erro}</Alert>}
        <Typography>
          Deseja remover a foto deste veículo? O veículo passará a exibir a imagem padrão.
        </Typography>
      </DialogContent>
      <DialogActions sx={{ p: 2.5 }}>
        <Button onClick={aoFechar} color="inherit" disabled={processando}>
          Cancelar
        </Button>
        <Button variant="contained" color="error" onClick={aoConfirmar} disabled={processando}>
          {processando && <CircularProgress size={18} color="inherit" sx={{ mr: 1 }} />}
          Remover foto
        </Button>
      </DialogActions>
    </Dialog>
  )
}
