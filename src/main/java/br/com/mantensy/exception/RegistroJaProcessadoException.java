package br.com.mantensy.exception;

public class RegistroJaProcessadoException extends RuntimeException {

	public RegistroJaProcessadoException() {
		super("O registro já foi aprovado ou recusado.");
	}
}
