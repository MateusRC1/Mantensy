package br.com.mantensy.exception;

public class AlertaResolucaoDuplicadoException extends RuntimeException {

	public AlertaResolucaoDuplicadoException() {
		super("O mesmo alerta não pode ser associado a mais de um item.");
	}
}
