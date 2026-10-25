package br.com.mantensy.exception;

public class SenhaInvalidaException extends RuntimeException {

	public SenhaInvalidaException() {
		super("A senha do solicitante é inválida");
	}
}
