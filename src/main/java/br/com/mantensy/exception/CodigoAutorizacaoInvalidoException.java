package br.com.mantensy.exception;

public class CodigoAutorizacaoInvalidoException extends RuntimeException {

	public static final String MENSAGEM = "Código de autorização inválido ou expirado.";

	public CodigoAutorizacaoInvalidoException() {
		super(MENSAGEM);
	}
}
