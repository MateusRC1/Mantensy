package br.com.autocare.autocare.exception;

public class AlertaJaResolvidoException extends RuntimeException {

	public AlertaJaResolvidoException(Long id) {
		super("O alerta de id " + id + " já foi resolvido");
	}
}
