package br.com.mantensy.exception;

public class ConfirmacaoSenhaInvalidaException extends RuntimeException {

	public ConfirmacaoSenhaInvalidaException() {
		super("A confirmação da senha não corresponde à senha informada.");
	}
}
