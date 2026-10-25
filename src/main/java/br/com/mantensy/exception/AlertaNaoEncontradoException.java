package br.com.mantensy.exception;

public class AlertaNaoEncontradoException extends RuntimeException {

	public AlertaNaoEncontradoException(Long id) {
		super("Alerta não encontrado para o id " + id);
	}
}
