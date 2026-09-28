package br.com.autocare.autocare.exception;

public class UsuarioNaoEncontradoException extends RuntimeException {

	public UsuarioNaoEncontradoException(Long id) {
		super("Usuário não encontrado para o id " + id);
	}

	public UsuarioNaoEncontradoException(String email) {
		super("Usuário não encontrado para o e-mail " + email);
	}
}
