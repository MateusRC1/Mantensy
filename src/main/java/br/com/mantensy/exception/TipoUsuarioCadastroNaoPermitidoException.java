package br.com.mantensy.exception;

public class TipoUsuarioCadastroNaoPermitidoException extends RuntimeException {

	public TipoUsuarioCadastroNaoPermitidoException() {
		super("O tipo de usuário informado não é permitido neste cadastro.");
	}
}
