package br.com.mantensy.exception;

public class OrigemRegistroInvalidaException extends RuntimeException {

	public OrigemRegistroInvalidaException() {
		super("A origem do registro é inválida");
	}
}
