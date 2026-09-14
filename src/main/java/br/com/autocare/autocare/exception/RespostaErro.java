package br.com.autocare.autocare.exception;

import java.util.Map;

public class RespostaErro {

	private final int status;
	private final String erro;
	private final String mensagem;
	private final Map<String, String> campos;

	public RespostaErro(int status, String erro, String mensagem, Map<String, String> campos) {
		this.status = status;
		this.erro = erro;
		this.mensagem = mensagem;
		this.campos = campos;
	}

	public int getStatus() {
		return status;
	}

	public String getErro() {
		return erro;
	}

	public String getMensagem() {
		return mensagem;
	}

	public Map<String, String> getCampos() {
		return campos;
	}
}
