package br.com.mantensy.exception;

public class GeracaoCodigoAutorizacaoException extends RuntimeException {

	public GeracaoCodigoAutorizacaoException() {
		super("Não foi possível gerar um código de autorização. Tente novamente.");
	}
}
