export const ANO_MINIMO_VEICULO = 1886
export const TAMANHO_MAXIMO_TEXTO_VEICULO = 255

export function obterAnoMaximoVeiculo() {
  return new Date().getFullYear() + 1
}

export function placaVeiculoValida(placa) {
  return /^[A-Z]{3}-?(?:[0-9]{4}|[0-9][A-Z][0-9]{2})$/i.test(placa.trim())
}

export function normalizarPlacaVisual(placa) {
  return placa.toUpperCase()
}

export function validarDadosCadastraisVeiculo(dados) {
  const erros = {}

  if (!dados.marca.trim()) {
    erros.marca = 'A marca é obrigatória.'
  } else if (dados.marca.length > TAMANHO_MAXIMO_TEXTO_VEICULO) {
    erros.marca = `A marca deve possuir no máximo ${TAMANHO_MAXIMO_TEXTO_VEICULO} caracteres.`
  }

  if (!dados.modelo.trim()) {
    erros.modelo = 'O modelo é obrigatório.'
  } else if (dados.modelo.length > TAMANHO_MAXIMO_TEXTO_VEICULO) {
    erros.modelo = `O modelo deve possuir no máximo ${TAMANHO_MAXIMO_TEXTO_VEICULO} caracteres.`
  }

  if (!dados.placa.trim()) {
    erros.placa = 'A placa é obrigatória.'
  } else if (!placaVeiculoValida(dados.placa)) {
    erros.placa = 'Informe uma placa válida no padrão antigo ou Mercosul.'
  }

  if (dados.ano !== '') {
    const ano = Number(dados.ano)
    const anoMaximo = obterAnoMaximoVeiculo()
    if (!/^\d+$/.test(dados.ano) || !Number.isInteger(ano) || ano < ANO_MINIMO_VEICULO || ano > anoMaximo) {
      erros.ano = `Informe um ano entre ${ANO_MINIMO_VEICULO} e ${anoMaximo}.`
    }
  }

  if (!dados.tipoCombustivel) {
    erros.tipoCombustivel = 'Selecione o tipo de combustível.'
  }

  return erros
}
