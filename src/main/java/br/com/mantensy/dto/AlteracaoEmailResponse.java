package br.com.mantensy.dto;

public class AlteracaoEmailResponse {

	private final String mensagem;
	private final UsuarioAutenticadoResponse usuario;

	public AlteracaoEmailResponse(String mensagem, UsuarioAutenticadoResponse usuario) {
		this.mensagem = mensagem;
		this.usuario = usuario;
	}

	public String getMensagem() {
		return mensagem;
	}

	public UsuarioAutenticadoResponse getUsuario() {
		return usuario;
	}
}
