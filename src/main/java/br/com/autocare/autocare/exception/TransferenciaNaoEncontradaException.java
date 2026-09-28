package br.com.autocare.autocare.exception;

public class TransferenciaNaoEncontradaException extends RuntimeException {

	public TransferenciaNaoEncontradaException(Long id) {
		super("Transferência de veículo não encontrada para o id " + id);
	}
}
