package br.com.mantensy.exception;

import java.util.Map;

public class RespostaErro {

	private final int status;
	private final String erro;
	private final String mensagem;
	private final Map<String, String> campos;
	private final String codigo;

	public RespostaErro(int status, String erro, String mensagem, Map<String, String> campos) {
		this(status, erro, mensagem, campos, null);
	}

	public RespostaErro(
			int status,
			String erro,
			String mensagem,
			Map<String, String> campos,
			String codigo) {
		this.status = status;
		this.erro = erro;
		this.mensagem = mensagem;
		this.campos = campos;
		this.codigo = codigo;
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

	public String getCodigo() {
		return codigo;
	}
}
