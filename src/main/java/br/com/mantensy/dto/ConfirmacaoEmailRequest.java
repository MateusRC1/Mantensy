package br.com.mantensy.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ConfirmacaoEmailRequest {

	@NotBlank(message = "O token de confirmação é obrigatório")
	@Pattern(
			regexp = "^[A-Za-z0-9_-]{43,128}$",
			message = "O token de confirmação possui formato inválido")
	private String token;

	public ConfirmacaoEmailRequest() {
	}

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}
}
