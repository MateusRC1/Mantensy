package br.com.autocare.autocare.dto;

import br.com.autocare.autocare.enums.TipoUsuario;

public class UsuarioResponse {

	private final Long id;
	private final String nome;
	private final String email;
	private final TipoUsuario tipoUsuario;
	private final Boolean ativo;

	public UsuarioResponse(Long id, String nome, String email, TipoUsuario tipoUsuario, Boolean ativo) {
		this.id = id;
		this.nome = nome;
		this.email = email;
		this.tipoUsuario = tipoUsuario;
		this.ativo = ativo;
	}

	public Long getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public String getEmail() {
		return email;
	}

	public TipoUsuario getTipoUsuario() {
		return tipoUsuario;
	}

	public Boolean getAtivo() {
		return ativo;
	}
}
