package br.com.autocare.autocare.dto;

import jakarta.validation.constraints.NotBlank;

public class UsuarioPerfilAtualizacaoRequest {

	@NotBlank(message = "O nome é obrigatório")
	private String nome;

	public UsuarioPerfilAtualizacaoRequest() {
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}
}
