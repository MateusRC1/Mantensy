package br.com.autocare.autocare.exception;

public class UsuarioNaoAutenticadoException extends RuntimeException {

	public UsuarioNaoAutenticadoException() {
		super("Usuário não autenticado.");
	}
}
