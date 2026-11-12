package br.com.mantensy.exception;

public class PropriedadeAtualNaoEncontradaException extends RuntimeException {

	public PropriedadeAtualNaoEncontradaException(Long veiculoId) {
		super("Não existe uma propriedade atual para o veículo de ID " + veiculoId + ".");
	}
}
