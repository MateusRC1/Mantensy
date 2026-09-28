package br.com.autocare.autocare.exception;

public class TransferenciaPendenteJaExisteException extends RuntimeException {

	public TransferenciaPendenteJaExisteException(Long veiculoId) {
		super("Já existe uma transferência pendente para o veículo de id " + veiculoId);
	}
}
