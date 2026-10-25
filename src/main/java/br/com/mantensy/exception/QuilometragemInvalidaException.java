package br.com.mantensy.exception;

public class QuilometragemInvalidaException extends RuntimeException {

	public QuilometragemInvalidaException() {
		super("A quilometragem informada não pode ser menor que a quilometragem atual do veículo");
	}
}
