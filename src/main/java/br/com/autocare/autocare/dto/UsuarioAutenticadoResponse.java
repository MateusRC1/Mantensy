package br.com.autocare.autocare.dto;

import br.com.autocare.autocare.enums.TipoUsuario;

public class UsuarioAutenticadoResponse {

	private final Long id;
	private final String nome;
	private final String email;
	private final TipoUsuario tipoUsuario;

	public UsuarioAutenticadoResponse(Long id, String nome, String email, TipoUsuario tipoUsuario) {
		this.id = id;
		this.nome = nome;
		this.email = email;
		this.tipoUsuario = tipoUsuario;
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
}
