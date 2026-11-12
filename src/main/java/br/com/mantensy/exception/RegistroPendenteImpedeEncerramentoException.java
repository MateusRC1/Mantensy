package br.com.mantensy.exception;

public class RegistroPendenteImpedeEncerramentoException extends RuntimeException {

	public RegistroPendenteImpedeEncerramentoException() {
		super("Existem registros de manutenção aguardando sua aprovação. Resolva as solicitações antes de encerrar a propriedade.");
	}
}
