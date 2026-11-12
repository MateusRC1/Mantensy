package br.com.mantensy.exception;

public class TransferenciaPendenteImpedeEncerramentoException extends RuntimeException {

	public TransferenciaPendenteImpedeEncerramentoException() {
		super("Existe uma transferência aguardando resposta. Cancele a solicitação antes de encerrar a propriedade.");
	}
}
