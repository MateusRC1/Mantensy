package br.com.autocare.autocare.exception;

public class RegistroVeiculoNaoEncontradoException extends RuntimeException {

	public RegistroVeiculoNaoEncontradoException(Long id) {
		super("Registro de veículo não encontrado para o id " + id);
	}
}
