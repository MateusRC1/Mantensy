package br.com.autocare.autocare.dto;

import jakarta.validation.constraints.NotNull;

public class RespostaTransferenciaRequest {

	@NotNull(message = "O usuário é obrigatório")
	private Long usuarioId;

	public RespostaTransferenciaRequest() {
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public void setUsuarioId(Long usuarioId) {
		this.usuarioId = usuarioId;
	}
}
