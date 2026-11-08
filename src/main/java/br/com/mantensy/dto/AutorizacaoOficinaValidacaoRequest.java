package br.com.mantensy.dto;

import jakarta.validation.constraints.NotBlank;

public class AutorizacaoOficinaValidacaoRequest {

	@NotBlank(message = "O código de autorização é obrigatório")
	private String codigo;

	public AutorizacaoOficinaValidacaoRequest() {
	}

	public String getCodigo() {
		return codigo;
	}

	public void setCodigo(String codigo) {
		this.codigo = codigo;
	}
}
