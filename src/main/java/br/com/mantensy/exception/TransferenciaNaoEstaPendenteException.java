package br.com.mantensy.exception;

public class TransferenciaNaoEstaPendenteException extends RuntimeException {

	public TransferenciaNaoEstaPendenteException(Long id) {
		super("A transferência de id " + id + " não está pendente");
	}
}
