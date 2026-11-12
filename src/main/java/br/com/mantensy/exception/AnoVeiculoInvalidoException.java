package br.com.mantensy.exception;

public class AnoVeiculoInvalidoException extends RuntimeException {

	public AnoVeiculoInvalidoException(int anoMinimo, int anoMaximo) {
		super("O ano deve estar entre " + anoMinimo + " e " + anoMaximo);
	}
}
