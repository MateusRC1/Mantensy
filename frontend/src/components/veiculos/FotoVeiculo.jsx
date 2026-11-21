import { useEffect, useRef, useState } from 'react'
import { Box, Button, ButtonBase, CircularProgress, Typography } from '@mui/material'
import { obterFotoVeiculo } from '../../api/veiculos'
import veiculoPadrao from '../../assets/veiculo-padrao.svg'

function mensagemErroCarregamento(falha) {
  if (!falha?.response) return 'Não foi possível carregar a foto.'
  if (falha.response.status === 401) return 'Sua sessão expirou.'
  if (falha.response.status === 403) return 'Sem permissão para visualizar a foto.'
  if (falha.response.status === 404) return 'Foto não encontrada.'
  if (falha.response.status === 500) return 'O servidor não conseguiu carregar a foto.'
  return 'Não foi possível carregar a foto.'
}

export default function FotoVeiculo({
  veiculoId,
  possuiFoto,
  chaveAtualizacao = 0,
  alt,
  altura = 160,
  aoAmpliar,
  aoUrlAlterada,
  sx,
}) {
  const [urlFoto, setUrlFoto] = useState('')
  const [carregando, setCarregando] = useState(false)
  const [erro, setErro] = useState('')
  const [tentativa, setTentativa] = useState(0)
  const urlAtualRef = useRef('')
  const aoUrlAlteradaRef = useRef(aoUrlAlterada)

  useEffect(() => {
    aoUrlAlteradaRef.current = aoUrlAlterada
  }, [aoUrlAlterada])

  useEffect(() => {
    let ativo = true
    const controle = new AbortController()

    if (urlAtualRef.current) {
      URL.revokeObjectURL(urlAtualRef.current)
      urlAtualRef.current = ''
    }
    setUrlFoto('')
    setErro('')
    aoUrlAlteradaRef.current?.('')

    if (!possuiFoto) {
      setCarregando(false)
      return () => controle.abort()
    }

    setCarregando(true)

    async function carregar() {
      try {
        const blob = await obterFotoVeiculo(veiculoId, controle.signal)
        if (!ativo) return

        const novaUrl = URL.createObjectURL(blob)
        urlAtualRef.current = novaUrl
        setUrlFoto(novaUrl)
        aoUrlAlteradaRef.current?.(novaUrl)
      } catch (falha) {
        if (!ativo || falha.code === 'ERR_CANCELED') return
        setErro(mensagemErroCarregamento(falha))
      } finally {
        if (ativo) setCarregando(false)
      }
    }

    carregar()

    return () => {
      ativo = false
      controle.abort()
      if (urlAtualRef.current) {
        URL.revokeObjectURL(urlAtualRef.current)
        urlAtualRef.current = ''
      }
    }
  }, [veiculoId, possuiFoto, chaveAtualizacao, tentativa])

  const imagem = (
    <Box
      sx={{
        position: 'relative',
        width: '100%',
        height: altura,
        overflow: 'hidden',
        bgcolor: '#EAF1FF',
        ...sx,
      }}
    >
      <Box
        component="img"
        src={urlFoto || veiculoPadrao}
        alt={urlFoto ? alt : `Imagem padrão do veículo. ${alt}`}
        sx={{
          width: '100%',
          height: '100%',
          display: 'block',
          objectFit: urlFoto ? 'cover' : 'contain',
        }}
      />

      {carregando && (
        <Box
          role="status"
          aria-label="Carregando foto do veículo"
          sx={{
            position: 'absolute',
            inset: 0,
            display: 'grid',
            placeItems: 'center',
            bgcolor: 'rgba(255, 255, 255, 0.72)',
          }}
        >
          <CircularProgress size={30} />
        </Box>
      )}

      {erro && !carregando && (
        <Box
          sx={{
            position: 'absolute',
            inset: 0,
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'center',
            gap: 0.5,
            px: 2,
            textAlign: 'center',
            bgcolor: 'rgba(255, 255, 255, 0.88)',
          }}
        >
          <Typography variant="caption" color="text.secondary">
            {erro}
          </Typography>
          <Button size="small" onClick={() => setTentativa((atual) => atual + 1)}>
            Tentar novamente
          </Button>
        </Box>
      )}
    </Box>
  )

  if (aoAmpliar && urlFoto && !carregando && !erro) {
    return (
      <ButtonBase
        onClick={aoAmpliar}
        aria-label="Ampliar foto do veículo"
        sx={{ width: '100%', display: 'block', borderRadius: 2, overflow: 'hidden' }}
      >
        {imagem}
      </ButtonBase>
    )
  }

  return imagem
}
