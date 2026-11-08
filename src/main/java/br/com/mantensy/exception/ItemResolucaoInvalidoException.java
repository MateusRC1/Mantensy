package br.com.mantensy.exception;

public class ItemResolucaoInvalidoException extends RuntimeException {

	public ItemResolucaoInvalidoException(Long itemRegistroId) {
		super("O item " + itemRegistroId + " não pertence ao registro que está sendo aprovado");
	}
}
