package br.com.mantensy.exception;

public class UsuarioNaoEhEmpresaException extends RuntimeException {

	public UsuarioNaoEhEmpresaException(Long usuarioId) {
		super("O usuário de id " + usuarioId + " não é do tipo EMPRESA");
	}
}
