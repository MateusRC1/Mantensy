package br.com.autocare.autocare.exception;

public class TransferenciaNaoEstaPendenteException extends RuntimeException {

	public TransferenciaNaoEstaPendenteException(Long id) {
		super("A transferência de id " + id + " não está pendente");
	}
}
