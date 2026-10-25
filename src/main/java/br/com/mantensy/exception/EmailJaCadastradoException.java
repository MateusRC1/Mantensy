package br.com.mantensy.exception;

public class EmailJaCadastradoException extends RuntimeException {

	public EmailJaCadastradoException() {
		super("O email informado já está cadastrado");
	}
}
