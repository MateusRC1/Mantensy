package br.com.mantensy.exception;

public class ConfirmacaoSenhaInvalidaException extends RuntimeException {

	public ConfirmacaoSenhaInvalidaException() {
		super("A confirmação da nova senha não corresponde à nova senha.");
	}
}
