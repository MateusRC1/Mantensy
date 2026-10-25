package br.com.mantensy.exception;

public class VeiculoNaoEncontradoException extends RuntimeException {

	public VeiculoNaoEncontradoException(Long id) {
		super("Veículo não encontrado para o id " + id);
	}
}
