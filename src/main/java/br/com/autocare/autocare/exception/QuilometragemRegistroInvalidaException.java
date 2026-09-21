package br.com.autocare.autocare.exception;

public class QuilometragemRegistroInvalidaException extends RuntimeException {

	public QuilometragemRegistroInvalidaException(Integer quilometragemAtual) {
		super("A quilometragem do registro não pode ser menor que a quilometragem atual do veículo: "
				+ quilometragemAtual);
	}
}
