package br.com.mantensy.exception;

public class SenhaAtualInvalidaException extends RuntimeException {

	public SenhaAtualInvalidaException() {
		super("Senha atual inválida.");
	}
}
