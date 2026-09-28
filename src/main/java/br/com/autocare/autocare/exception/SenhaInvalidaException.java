package br.com.autocare.autocare.exception;

public class SenhaInvalidaException extends RuntimeException {

	public SenhaInvalidaException() {
		super("A senha do solicitante é inválida");
	}
}
