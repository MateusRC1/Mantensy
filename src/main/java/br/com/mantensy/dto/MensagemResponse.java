package br.com.mantensy.dto;

public class MensagemResponse {

	private final String mensagem;

	public MensagemResponse(String mensagem) {
		this.mensagem = mensagem;
	}

	public String getMensagem() {
		return mensagem;
	}
}
