package br.com.autocare.autocare.exception;

public class AlertaDuplicadoNoRegistroException extends RuntimeException {

	public AlertaDuplicadoNoRegistroException(Long alertaId) {
		super("O alerta de id " + alertaId + " foi informado mais de uma vez no registro");
	}
}
