package br.com.autocare.autocare.exception;

public class AlertaNaoEncontradoException extends RuntimeException {

	public AlertaNaoEncontradoException(Long id) {
		super("Alerta não encontrado para o id " + id);
	}
}
