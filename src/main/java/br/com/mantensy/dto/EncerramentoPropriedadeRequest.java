package br.com.mantensy.dto;

import jakarta.validation.constraints.NotBlank;

public class EncerramentoPropriedadeRequest {

	@NotBlank(message = "A senha atual é obrigatória.")
	private String senhaAtual;

	public EncerramentoPropriedadeRequest() {
	}

	public String getSenhaAtual() {
		return senhaAtual;
	}

	public void setSenhaAtual(String senhaAtual) {
		this.senhaAtual = senhaAtual;
	}
}
