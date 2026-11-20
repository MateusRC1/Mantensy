package br.com.mantensy.exception;

public class TokenConfirmacaoEmailInvalidoException extends RuntimeException {

	public TokenConfirmacaoEmailInvalidoException() {
		super("Este link de confirmação é inválido ou expirou.");
	}
}
