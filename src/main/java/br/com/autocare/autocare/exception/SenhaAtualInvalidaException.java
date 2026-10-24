package br.com.autocare.autocare.exception;

public class SenhaAtualInvalidaException extends RuntimeException {

	public SenhaAtualInvalidaException() {
		super("Senha atual inválida.");
	}
}
