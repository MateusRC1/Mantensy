package br.com.autocare.autocare.exception;

public class UsuarioNaoEhProprietarioException extends RuntimeException {

	public UsuarioNaoEhProprietarioException(Long usuarioId) {
		super("O usuário de id " + usuarioId + " não é do tipo PROPRIETARIO");
	}
}
