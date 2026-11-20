package br.com.mantensy.exception;

public class EmailNaoVerificadoException extends RuntimeException {

	public EmailNaoVerificadoException() {
		super("Seu e-mail ainda não foi confirmado.");
	}
}
