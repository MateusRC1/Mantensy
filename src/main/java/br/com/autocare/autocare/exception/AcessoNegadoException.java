package br.com.autocare.autocare.exception;

public class AcessoNegadoException extends RuntimeException {

	public static final String MENSAGEM = "Você não possui permissão para acessar este recurso.";

	public AcessoNegadoException() {
		super(MENSAGEM);
	}
}
