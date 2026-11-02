package br.com.mantensy.exception;

public class ResolucaoAlertaNaoPermitidaException extends RuntimeException {

	public ResolucaoAlertaNaoPermitidaException() {
		super("Registros de abastecimento não podem resolver alertas");
	}
}
