package br.com.mantensy.enums;

public enum EventoNotificacao {

	CONFIRMACAO_CADASTRO(false),
	ALERTA_PROXIMO(true),
	ALERTA_VENCIDO(true),
	CONFIRMACAO_ALTERACAO_EMAIL(false);

	private final boolean agrupavel;

	EventoNotificacao(boolean agrupavel) {
		this.agrupavel = agrupavel;
	}

	public boolean isAgrupavel() {
		return agrupavel;
	}
}
