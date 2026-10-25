package br.com.mantensy.exception;

public class UsuarioNaoAutenticadoException extends RuntimeException {

	public UsuarioNaoAutenticadoException() {
		super("Usuário não autenticado.");
	}
}
