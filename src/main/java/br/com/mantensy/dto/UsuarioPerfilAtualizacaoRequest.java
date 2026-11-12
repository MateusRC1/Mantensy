package br.com.mantensy.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UsuarioPerfilAtualizacaoRequest {

	@NotBlank(message = "O nome é obrigatório")
	@Size(max = 255, message = "O nome deve possuir no máximo 255 caracteres")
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
