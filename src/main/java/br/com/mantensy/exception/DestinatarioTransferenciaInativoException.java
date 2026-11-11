package br.com.mantensy.exception;

public class DestinatarioTransferenciaInativoException extends RuntimeException {

	public DestinatarioTransferenciaInativoException() {
		super("O destinatário informado não está disponível para receber transferências.");
	}
}
