package br.com.mantensy.exception;

public class TipoCombustivelVeiculoNaoInformadoException extends RuntimeException {

	public TipoCombustivelVeiculoNaoInformadoException() {
		super("Informe o tipo de combustível do veículo antes de registrar um abastecimento.");
	}
}
