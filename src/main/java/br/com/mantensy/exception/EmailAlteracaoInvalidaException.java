package br.com.mantensy.exception;

public class EmailAlteracaoInvalidaException extends RuntimeException {

	public EmailAlteracaoInvalidaException() {
		super("O novo e-mail deve ser diferente do e-mail atual.");
	}
}
