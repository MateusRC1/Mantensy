package br.com.mantensy.exception;

public class TransferenciaParaMesmoUsuarioException extends RuntimeException {

	public TransferenciaParaMesmoUsuarioException() {
		super("O destinatário da transferência deve ser diferente do solicitante");
	}
}
