package br.com.mantensy.exception;

public class PlacaInvalidaException extends RuntimeException {

	public PlacaInvalidaException() {
		super("A placa informada é inválida");
	}
}
