package br.com.mantensy.exception;

public class ResolucaoAlertaEmpresaNaoPermitidaException extends RuntimeException {

	public ResolucaoAlertaEmpresaNaoPermitidaException() {
		super("Registros enviados por empresa não podem indicar alertas para resolução");
	}
}
