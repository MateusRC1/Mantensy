package br.com.mantensy.exception;

public class EmailConfirmacaoIndisponivelException extends RuntimeException {

	public EmailConfirmacaoIndisponivelException() {
		super("Este endereço de e-mail não está mais disponível.");
	}
}
