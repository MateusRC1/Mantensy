package br.com.mantensy.exception;

public class ItemResolucaoDuplicadoException extends RuntimeException {

	public ItemResolucaoDuplicadoException() {
		super("Um item do registro pode resolver no máximo um alerta.");
	}
}
