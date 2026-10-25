package br.com.mantensy.exception;

public class PlacaJaCadastradaException extends RuntimeException {

	public PlacaJaCadastradaException() {
		super("A placa informada já está cadastrada");
	}
}
