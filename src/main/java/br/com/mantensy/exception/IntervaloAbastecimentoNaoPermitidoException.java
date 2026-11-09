package br.com.mantensy.exception;

public class IntervaloAbastecimentoNaoPermitidoException extends RuntimeException {

	public IntervaloAbastecimentoNaoPermitidoException() {
		super("Registros de abastecimento não podem possuir intervalos de manutenção.");
	}
}
