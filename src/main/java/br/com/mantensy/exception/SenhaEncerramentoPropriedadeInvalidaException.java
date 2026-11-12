package br.com.mantensy.exception;

public class SenhaEncerramentoPropriedadeInvalidaException extends RuntimeException {

	public SenhaEncerramentoPropriedadeInvalidaException() {
		super("Senha atual inválida.");
	}
}
